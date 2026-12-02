package com.goreecloud.launcher

import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/** Explicit, one-shot query only. No local catalog, history, identifiers, files or PINs sent. */
internal object SearchAi {
    const val ENDPOINT="https://openrouter.ai/api/v1/chat/completions"
    const val DEFAULT_MODEL="openrouter/auto"
    data class Config(val model:String,val token:String)
    fun valid(config:Config)=config.model.isNotBlank()&&config.model.length<=128&&config.model.none{it.isISOControl()}&&config.token.isNotBlank()&&config.token.length<=4096&&config.token.none{it.isISOControl()}
    fun ask(config:Config,query:String,approved:Boolean):String {
        require(approved&&query.isNotBlank()&&query.length<=UniversalSearch.MAX_QUERY)
        require(valid(config))
        val dest=ENDPOINT
        val messages=JSONArray().put(JSONObject().put("role","user").put("content",query))
        val body=JSONObject().put("model",config.model).put("messages",messages)
        body.put("max_tokens",512).put("stream",false).put("provider",JSONObject().put("data_collection","deny"))
        val connection=URL(dest).openConnection() as HttpsURLConnection
        try{
            connection.instanceFollowRedirects=false
            connection.connectTimeout=10_000
            connection.readTimeout=30_000
            connection.requestMethod="POST"
            connection.useCaches=false
            connection.doOutput=true
            connection.setRequestProperty("Authorization","Bearer "+config.token)
            connection.setRequestProperty("Content-Type","application/json")
            connection.setRequestProperty("Accept","application/json")
            connection.outputStream.use{it.write(body.toString().toByteArray(Charsets.UTF_8))}
            check(connection.responseCode in 200..299){"Provider request failed"}
            val bytes=connection.inputStream.use{input->
                val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(4096)
                while(true){val n=input.read(buffer);if(n<0)break;check(out.size()+n<=262144);out.write(buffer,0,n)}
                out.toByteArray()
            }
            val result=JSONObject(String(bytes,Charsets.UTF_8))
            val answer=result.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
            return answer.trim().take(12000).ifBlank{error("Empty AI answer")}
        }finally{connection.disconnect()}
    }
}
