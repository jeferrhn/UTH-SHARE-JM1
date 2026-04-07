package com.example.proyecto_final.utils

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class SignatureView(context: Context, attrs: AttributeSet) : View(context, attrs) {
    
    private val path = Path()
    private val paint = Paint().apply {
        isAntiAlias = true
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND // Puntas redondeadas
        strokeWidth = 10f // Mayor grosor
    }

    private var lastX = 0f
    private var lastY = 0f

    override fun onDraw(canvas: Canvas) {
        canvas.drawPath(path, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                path.moveTo(x, y)
                lastX = x
                lastY = y
            }
            MotionEvent.ACTION_MOVE -> {
                // Interpolación de trazo suave
                val midX = (lastX + x) / 2
                val midY = (lastY + y) / 2
                path.quadTo(lastX, lastY, midX, midY)
                lastX = x
                lastY = y
            }
            MotionEvent.ACTION_UP -> {
                path.lineTo(x, y)
            }
            else -> return false
        }

        invalidate()
        return true
    }

    // Limpiar lienzo
    fun clear() {
        path.reset()
        invalidate()
    }

    // Verificar si está vacío
    fun isEmpty(): Boolean = path.isEmpty

    // Generar bitmap (Fondo blanco)
    fun getSignatureBitmap(): Bitmap? {
        if (width <= 0 || height <= 0) return null
        
        return try {
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                val canvas = Canvas(this)
                canvas.drawColor(Color.WHITE)
                this@SignatureView.draw(canvas)
            }
        } catch (e: OutOfMemoryError) {
            null
        }
    }
}
