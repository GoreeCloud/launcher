package com.goreecloud.launcher

/** Page metadata is local and follows the page's saved shortcut/widget data. */
internal object HomePageSettings {
    const val DEFAULT_KEY="default_home_page"
    const val PRIMARY_KEY="primary_home_page"
    const val MAX_NAME=32
    fun nameKey(index:Int)="home_page_name_$index"
    fun owns(key:String)=key==DEFAULT_KEY||key==PRIMARY_KEY||Regex("home_page_name_[0-7]").matches(key)
    fun validName(name:String)=Personalization.validText(name,MAX_NAME)
    fun validOptional(name:String)=name.isEmpty()||validName(name)
    fun defaultIndex(value:Int,count:Int)=if(value in 0 until count)value else 0
    fun title(index:Int,custom:String?,primary:Int=0)=custom?.takeIf(::validName)?:if(index==primary)"Main home" else "Home ${index+1}"
}
