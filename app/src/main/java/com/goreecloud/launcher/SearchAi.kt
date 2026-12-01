package com.goreecloud.launcher

import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import java.net.URI
import javax.net.ssl.HttpsURLConnection

/** Explicit, one-shot query only. No local catalog, history, identifiers, files or PINs sent. */
internal object SearchAi {
    const val OPENROUTER="OpenRouter"
    const val GOREECLOUD="GoreeCloud AI"
    data class Config(val provider:String,val endpoint:String,val model:String,val token:String)
    fun endpoint(provider:String,base:String):String? {
        if(provider==OPENROUTER)return "https://openrouter.ai/api/v1/chat/completions"
        if(provider!=GOREECLOUD)return null
        return runCatching{
            val uri=URI(base.trim())
            require(uri.scheme=="https"&&uri.host!=null&&uri.userInfo==null&&uri.query==null&&uri.fragment==null&&uri.path.orEmpty().trim('/').isEmpty())
            "https://"+uri.rawAuthority+"/api/v1/chat"
        }.getOrNull()
    }
    fun ask(config:Config,query:String,approved:Boolean):String {
        require(approved&&query.isNotBlank()&&query.length<=UniversalSearch.MAX_QUERY)
        require(config.model.length in 1..128&&config.token.length in 1..4096&&config.token.none{it.isISOControl()})
        val dest=endpoint(config.provider,config.endpoint)?:error("Invalid HTTPS endpoint")
        val messages=JSONArray().put(JSONObject().put("role","user").put("content",query))
        val body=JSONObject().put("model",config.model).put("messages",messages)
        if(config.provider==GOREECLOUD)body.put("provider","ollama").put("allow_cloud_processing",false).put("allow_local_fallback",false).put("max_output_tokens",512)
        else body.put("max_tokens",512).put("stream",false).put("provider",JSONObject().put("data_collection","deny"))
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
            val answer=if(config.provider==GOREECLOUD)result.getString("content")else result.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
            return answer.trim().take(12000).ifBlank{error("Empty AI answer")}
        }finally{connection.disconnect()}
    }
}
