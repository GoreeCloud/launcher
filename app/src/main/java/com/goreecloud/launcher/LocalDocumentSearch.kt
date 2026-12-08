package com.goreecloud.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.CancellationSignal
import android.os.Process
import android.provider.DocumentsContract
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.SynchronousQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/** Local external-storage provider only. No persistable grants, indexing, or content reads. */
internal object LocalDocumentSearch {
    private const val AUTHORITY="com.android.externalstorage.documents"
    // A stuck provider cannot create unbounded workers or pending queries.
    private val worker=ThreadPoolExecutor(0,1,15,TimeUnit.SECONDS,SynchronousQueue<Runnable>(),
        { task->Thread(task,"launcher-file-search").apply{isDaemon=true} })
    data class Outcome(val result:LocalFileScan.Result?=null,val issue:String?=null)
    private fun readable(context:Context,uri:Uri)=context.checkUriPermission(uri,Process.myPid(),Process.myUid(),Intent.FLAG_GRANT_READ_URI_PERMISSION)==PackageManager.PERMISSION_GRANTED
    fun allowed(context:Context,tree:Uri):Boolean=runCatching{
        tree.scheme=="content"&&tree.authority==AUTHORITY&&DocumentsContract.isTreeUri(tree)&&
            LocalFileScan.validId(DocumentsContract.getTreeDocumentId(tree))&&readable(context,tree)
    }.getOrDefault(false)
    fun picker()=Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply{
        putExtra(Intent.EXTRA_LOCAL_ONLY,true)
        // A navigation hint only; the picker must still obtain an explicit user grant.
        putExtra(DocumentsContract.EXTRA_INITIAL_URI,DocumentsContract.buildDocumentUri(AUTHORITY,"primary:Documents"))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    suspend fun search(context:Context,tree:Uri,query:String):Outcome {
        if(!allowed(context,tree))return Outcome(issue="Folder access unavailable. Choose a local folder again.")
        if(!LocalFileScan.validQuery(query))return Outcome(issue="Enter at least two characters.")
        return withTimeoutOrNull(8000){
            suspendCancellableCoroutine<Outcome>{ continuation->
                val signal=CancellationSignal()
                continuation.invokeOnCancellation{signal.cancel()}
                try{
                    worker.execute{
                        val outcome=try{
                            val root=DocumentsContract.getTreeDocumentId(tree)
                            val check={
                                signal.throwIfCanceled()
                                if(!allowed(context,tree))throw SecurityException("Folder access revoked")
                            }
                            val result=LocalFileScan.scan(root,query,check){parent,remaining->
                                check()
                                val uri=DocumentsContract.buildChildDocumentsUriUsingTree(tree,parent)
                                val nodes=mutableListOf<LocalFileScan.Node>()
                                val projection=arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE)
                                val more=context.contentResolver.query(uri,projection,null,null,null,signal)?.use{cursor->
                                    while(nodes.size<remaining&&cursor.moveToNext()){
                                        check()
                                        nodes.add(LocalFileScan.Node(cursor.getString(0).orEmpty(),cursor.getString(1).orEmpty(),cursor.getString(2).orEmpty()))
                                    }
                                    nodes.size==remaining&&cursor.moveToNext()
                                }?:throw IllegalStateException("Provider unavailable")
                                LocalFileScan.Page(nodes,more)
                            }
                            check()
                            Outcome(result)
                        }catch(_:SecurityException){Outcome(issue="Folder access unavailable. Choose it again.")}
                        catch(_:Exception){Outcome(issue="File provider unavailable. Try again.")}
                        if(continuation.isActive)continuation.resume(outcome)
                    }
                }catch(_:RejectedExecutionException){
                    if(continuation.isActive)continuation.resume(Outcome(issue="Previous file search is stopping. Retry."))
                }
            }
        }?:Outcome(issue="File search timed out. Choose a smaller folder or retry.")
    }
    /** The caller supplies only a current rendered result from the same granted tree. */
    fun open(context:Context,tree:Uri,node:LocalFileScan.Node):Boolean=runCatching{
        if(!allowed(context,tree)||!LocalFileScan.validId(node.id)||node.mime==LocalFileScan.DIRECTORY)return false
        val uri=DocumentsContract.buildDocumentUriUsingTree(tree,node.id)
        if(!readable(context,uri))return false
        val intent=Intent(Intent.ACTION_VIEW).setDataAndType(uri,node.mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
