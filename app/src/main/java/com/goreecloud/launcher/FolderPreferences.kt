package com.goreecloud.launcher

/** Native folder presentation preferences; membership and app authorization are separate. */
internal data class FolderPreferences(
    val columns:Int=DEFAULT_COLUMNS,val preview:String="grid",val shape:String="rounded",
    val window:String="panel",val scroll:String="vertical",val sort:String="saved",
    val labels:Boolean=true,val title:Boolean=true,val tone:String="frosted",val search:Boolean=false,val opacity:Int=100,val rows:Int=0
){
    companion object {
        val previews=linkedMapOf("grid" to "Grid","first" to "First app icon","stack" to "Stack","symbol" to "Folder symbol")
        val shapes=linkedMapOf("rounded" to "Rounded","circle" to "Circle","square" to "Square")
        val windows=linkedMapOf("panel" to "Floating panel","expanded" to "Expanded")
        val scrolling=linkedMapOf("vertical" to "Vertical","horizontal" to "Horizontal")
        val sorts=linkedMapOf("saved" to "Saved order","alphabetical" to "Alphabetical","frequent" to "Most used","recent" to "Most recent")
        val tones=linkedMapOf("light" to "White","themed" to "Theme surface","dark" to "Dark",
            "frosted" to "Frosted","glass" to "Soft glass","lagoon" to "Lagoon","lavender" to "Lavender",
            "rose" to "Rose","sand" to "Sand","mint" to "Mint")
        const val OPACITY="folder_opacity"
        val opacityRange=80..100
        fun opacity(raw:Any?)=(raw as? Int?:100).coerceIn(opacityRange)
        val enums=mapOf("folder_preview" to previews.keys,"folder_shape" to shapes.keys,"folder_window" to windows.keys,
            "folder_scroll" to scrolling.keys,"folder_sort" to sorts.keys,"folder_tone" to tones.keys)
        val bools=setOf("folder_labels","folder_title","folder_search")
        const val COLUMNS="folder_columns"
        /** As many as the app drawer, so an open folder shows most of its apps at once. */
        const val DEFAULT_COLUMNS=5
        /** The first default was three; it is replaced once. A later choice of three stays. */
        const val MORE_APPS="folder_more_apps_v1"
        val columnRange=2..5
        const val ROWS="folder_rows"
        /** Zero sizes the folder to its apps. */
        val rowRange=0..6
        fun rowsLabel(rows:Int)=if(rows==0)"Auto" else rows.toString()
        fun from(p:Map<String,*>):FolderPreferences {
            fun value(key:String,default:String)=(p[key] as? String)?.takeIf{it in enums.getValue(key)}?:default
            return FolderPreferences((p[COLUMNS] as? Int?:DEFAULT_COLUMNS).coerceIn(columnRange),value("folder_preview","grid"),
                value("folder_shape","rounded"),value("folder_window","panel"),value("folder_scroll","vertical"),
                value("folder_sort","saved"),p["folder_labels"] as? Boolean?:true,p["folder_title"] as? Boolean?:true,value("folder_tone","frosted"),p["folder_search"] as? Boolean?:false,opacity(p[OPACITY]),(p[ROWS] as? Int?:0).coerceIn(rowRange))
        }
        fun visible(members:List<String>,labels:Map<String,String>,hidden:Set<String>,
                    records:Map<String,UsageRank.Record>,sort:String):List<String>{
            val eligible=members.distinct().filter{it in labels&&it !in hidden}
            return when(sort){
                "alphabetical"->eligible.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER){labels.getValue(it)})
                "frequent","recent"->UsageRank.rank(eligible,records,sort)
                else->eligible
            }
        }
        fun filtered(visible:List<String>,labels:Map<String,String>,query:String)=
            visible.filter{labels[it]?.contains(query.trim().take(120),ignoreCase=true)==true}
        /** Reserve two 16sp label lines plus icon/label separation and breathing room. */
        fun tileHeight(iconSize:Int,labels:Boolean,expanded:Boolean,fontScale:Float):Int{
            val scale=(fontScale.takeIf{it.isFinite()}?:1f).coerceIn(1f,3f)
            val icon=iconSize.coerceIn(40,56)
            val content=icon+if(labels)kotlin.math.ceil(32*scale).toInt()+18 else 12
            return maxOf(if(expanded)96 else 76,content)
        }
        fun effectiveColumns(requested:Int,width:Int,fontScale:Float):Int {
            val scale=(fontScale.takeIf{it.isFinite()}?:1f).coerceIn(1f,3f)
            return minOf(requested.coerceIn(columnRange),(width/(68*scale)).toInt().coerceAtLeast(1))
        }
    }
}
