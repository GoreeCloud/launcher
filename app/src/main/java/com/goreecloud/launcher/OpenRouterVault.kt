package com.goreecloud.launcher

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Optional encrypted, device-local credentials. Not part of layout export. */
internal class OpenRouterVault(context:Context){
    private val prefs=context.getSharedPreferences("openrouter_vault",Context.MODE_PRIVATE)
    private val alias="goreecloud.launcher.openrouter.aes.v1"
    private fun key(create:Boolean):SecretKey{
        val store=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        val existing=store.getKey(alias,null) as? SecretKey
        if(existing!=null)return existing
        check(create){"Credential key unavailable"}
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply{
            init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).setRandomizedEncryptionRequired(true).build())
        }.generateKey()
    }
    @Synchronized fun load():SearchAi.Config?{
        val raw=prefs.getString("encrypted_config",null)?:return null
        return runCatching{
            require(raw.length in 1..24000)
            val parts=raw.split(':');require(parts.size==2)
            val iv=Base64.decode(parts[0],Base64.NO_WRAP);require(iv.size==12)
            val cipher=Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE,key(false),GCMParameterSpec(128,iv))
            val plain=cipher.doFinal(Base64.decode(parts[1],Base64.NO_WRAP))
            try{
                val data=JSONObject(String(plain,Charsets.UTF_8))
                SearchAi.Config(data.getString("model"),data.getString("token")).also{require(SearchAi.valid(it))}
            }finally{plain.fill(0)}
        }.getOrNull()
    }
    @Synchronized fun save(config:SearchAi.Config):Boolean=runCatching{
        require(SearchAi.valid(config))
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,key(true))
        val bytes=JSONObject().put("model",config.model).put("token",config.token).toString().toByteArray(Charsets.UTF_8)
        val sealed=try{cipher.doFinal(bytes)}finally{bytes.fill(0)}
        prefs.edit().putString("encrypted_config",Base64.encodeToString(cipher.iv,Base64.NO_WRAP)+":"+Base64.encodeToString(sealed,Base64.NO_WRAP)).commit()
    }.getOrDefault(false)
    @Synchronized fun clear():Boolean=prefs.edit().remove("encrypted_config").commit()
}
