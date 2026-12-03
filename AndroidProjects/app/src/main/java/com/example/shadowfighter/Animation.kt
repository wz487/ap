package com.example.shadowfighter

import android.graphics.Bitmap

class Animation(
    val frames: List<Bitmap>,
    val frameDuration: Float,
    val loop: Boolean=true
    ) {
    var time=0f
    var currentIndex=0
    var finished=false
    fun update(dt: Float){
        if(finished||frames.isEmpty())return
        time+=dt
        while(time>=frameDuration){
            time-=frameDuration
            currentIndex++
            if(currentIndex>=frames.size){
                if(loop) currentIndex=0
                else{currentIndex=frames.size-1;finished=true;break}
            }
        }
    }
    fun reset(){time=0f;currentIndex=0;finished=false}
    fun current(): Bitmap?{
        if(frames.isEmpty()) return null
        val i=currentIndex.coerceIn(0,frames.size-1)
        return frames[i]
    }

}