package com.goreecloud.launcher

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import android.util.Base64

/** Launcher-local gate, not an Android-wide security boundary. Never exported in layout backups. */
internal class AppPinStore(context:Context){
    private val prefs=context.getSharedPreferences("launcher_app_locks",Context.MODE_PRIVATE)
    private val random=SecureRandom()
    private val alias="goreecloud.launcher.pin.hmac.v1"
    private fun key():SecretKey {
        val ks=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        return (ks.getKey(alias,null) as? SecretKey)?:KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256,"AndroidKeyStore").apply{
            init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY).setKeySize(256).build())
        }.generateKey()
    }
    private fun tag(pkg:String,salt:ByteArray,pin:String):ByteArray=Mac.getInstance("HmacSHA256").run{
        init(key());update(pkg.toByteArray(Charsets.UTF_8));update(0.toByte());update(salt);doFinal(pin.toByteArray(Charsets.US_ASCII))
    }
    private fun encode(b:ByteArray)=Base64.encodeToString(b,Base64.NO_WRAP)
    private fun decode(s:String)=Base64.decode(s,Base64.NO_WRAP)
    fun locked(pkg:String)=prefs.contains("pin:$pkg")
    /** Tells that an app was locked or unlocked, never the PIN. */
    fun watch(listener:android.content.SharedPreferences.OnSharedPreferenceChangeListener)=prefs.registerOnSharedPreferenceChangeListener(listener)
    fun unwatch(listener:android.content.SharedPreferences.OnSharedPreferenceChangeListener)=prefs.unregisterOnSharedPreferenceChangeListener(listener)
    @Synchronized fun lock(pkg:String,pin:String):Boolean {
        if(!validPin(pin)||locked(pkg))return false
        return runCatching{
            val salt=ByteArray(16).also{random.nextBytes(it)}
            prefs.edit().putString("pin:$pkg",encode(salt)+":"+encode(tag(pkg,salt,pin))).commit()
        }.getOrDefault(false)
    }
    fun remaining(pkg:String,now:Long=System.currentTimeMillis())=(prefs.getLong("until:$pkg",0L)-now).coerceIn(0L,LOCKOUT_MS)
    @Synchronized fun verify(pkg:String,pin:String,remove:Boolean=false):Boolean {
        if(!locked(pkg)||remaining(pkg)>0||!validPin(pin))return false
        return runCatching{
            val record=prefs.getString("pin:$pkg","").orEmpty().split(':')
            val ok=record.size==2&&MessageDigest.isEqual(decode(record[1]),tag(pkg,decode(record[0]),pin))
            val editor=prefs.edit()
            if(ok){editor.remove("attempt:$pkg").remove("until:$pkg");if(remove)editor.remove("pin:$pkg");editor.commit()}
            else{
                val count=prefs.getInt("attempt:$pkg",0)+1
                if(count>=5)editor.putInt("attempt:$pkg",0).putLong("until:$pkg",System.currentTimeMillis()+LOCKOUT_MS)
                else editor.putInt("attempt:$pkg",count)
                editor.commit();false
            }
        }.getOrDefault(false)
    }
    companion object {
        const val LOCKOUT_MS=60_000L
        fun validPin(pin:String)=pin.length in 4..6&&pin.all{it in '0'..'9'}
    }
}
