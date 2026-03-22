package com.example.myapplication

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.random.Random

class GameView(context: Context) : View(context) {

    private val skyColor = Color.parseColor("#71D6E8")
    private val cloudColor = Color.parseColor("#F8F4E8")
    private val cityColor = Color.parseColor("#DDE9DD")
    private val groundColor = Color.parseColor("#63DB63")
    private val grassLineColor = Color.parseColor("#86C83D")
    private val pipeColor = Color.parseColor("#55C149")
    private val pipeBorderColor = Color.parseColor("#2E7D32")

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 80f
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }

    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 42f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    private val overPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 56f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    private val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 36f
        textAlign = Paint.Align.CENTER
    }

    private lateinit var birdDrawable: Drawable

    private var screenW = 0
    private var screenH = 0

    // birdX, birdY là tâm của chim
    private var birdX = 0f
    private var birdY = 0f
    private var birdSize = 90f
    private var velocity = 0f

    private val gravity = 0.9f
    private val jumpForce = -12f

    private var groundTop = 0f
    private var score = 0
    private var gameOver = false
    private var started = false

    private data class Pipe(
        var x: Float,
        var gapTop: Float,
        var gapHeight: Float,
        var counted: Boolean = false
    )

    private val pipes = mutableListOf<Pipe>()
    private val pipeWidth = 110f
    private val pipeSpacing = 420f
    private val minGapHeight = 300f

    init {
        isFocusable = true
        birdDrawable = context.getDrawable(R.drawable.ic_bird_preview)!!
    }

    private fun setupGame() {
        birdX = screenW * 0.28f
        birdY = screenH * 0.40f
        velocity = 0f
        score = 0
        gameOver = false
        started = false

        pipes.clear()

        var startX = screenW + 250f
        repeat(3) {
            pipes.add(createPipe(startX))
            startX += pipeSpacing
        }
    }

    private fun createPipe(x: Float): Pipe {
        val topMin = 140f
        val topMax = max(topMin + 50f, groundTop - minGapHeight - 140f)
        val gapTop = Random.nextFloat() * (topMax - topMin) + topMin
        return Pipe(x, gapTop, minGapHeight)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        screenW = w
        screenH = h
        birdSize = w * 0.14f
        groundTop = screenH - 132f
        setupGame()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (screenW == 0 || screenH == 0) return

        drawBackground(canvas)

        if (started && !gameOver) {
            updateGame()
        }

        drawPipes(canvas)
        drawBird(canvas)
        drawScore(canvas)

        if (!started && !gameOver) {
            drawStartHint(canvas)
        }

        if (gameOver) {
            drawGameOver(canvas)
        }

        postInvalidateOnAnimation()
    }

    private fun updateGame() {
        velocity += gravity
        birdY += velocity

        val speed = 6f

        for (pipe in pipes) {
            pipe.x -= speed

            if (!pipe.counted && pipe.x + pipeWidth < birdX - birdSize / 2) {
                pipe.counted = true
                score++
            }
        }

        val first = pipes.firstOrNull()
        if (first != null && first.x + pipeWidth < 0) {
            pipes.removeAt(0)
            val lastX = pipes.last().x
            pipes.add(createPipe(lastX + pipeSpacing))
        }

        checkCollision()
    }

    private fun checkCollision() {
        val half = birdSize / 2f
        val padding = birdSize * 0.2f

        if (birdY - half <= 0) {
            gameOver = true
            return
        }

        if (birdY + half >= groundTop) {
            gameOver = true
            return
        }

        val birdRect = RectF(
            birdX - half + padding,
            birdY - half + padding,
            birdX + half - padding,
            birdY + half - padding
        )

        for (pipe in pipes) {
            val topRect = RectF(pipe.x, 0f, pipe.x + pipeWidth, pipe.gapTop)
            val bottomRect = RectF(
                pipe.x,
                pipe.gapTop + pipe.gapHeight,
                pipe.x + pipeWidth,
                groundTop
            )

            if (RectF.intersects(birdRect, topRect) || RectF.intersects(birdRect, bottomRect)) {
                gameOver = true
                return
            }
        }
    }

    private fun drawBackground(canvas: Canvas) {
        canvas.drawColor(skyColor)

        val cloudTop = screenH - 240f
        val cityTop = screenH - 198f

        paint.color = cloudColor
        canvas.drawRect(0f, cloudTop, screenW.toFloat(), cityTop, paint)

        for (i in 0..8) {
            val cx = i * (screenW / 8f)
            canvas.drawCircle(cx.toFloat(), cloudTop + 12f, 28f, paint)
            canvas.drawCircle(cx + 22f, cloudTop + 4f, 22f, paint)
        }

        paint.color = cityColor
        canvas.drawRect(0f, cityTop, screenW.toFloat(), groundTop, paint)

        paint.color = Color.parseColor("#BFCFC3")
        var x = 8f
        while (x < screenW) {
            val bw = 16f
            val bh = 22f + (x.toInt() % 26)
            canvas.drawRect(x, groundTop - bh, x + bw, groundTop, paint)
            x += 22f
        }

        paint.color = grassLineColor
        canvas.drawRect(0f, groundTop, screenW.toFloat(), groundTop + 6f, paint)

        paint.color = groundColor
        canvas.drawRect(0f, groundTop + 6f, screenW.toFloat(), screenH.toFloat(), paint)
    }

    private fun drawBird(canvas: Canvas) {
        val angle = (velocity * 3).coerceIn(-30f, 60f)

        canvas.save()
        canvas.rotate(angle, birdX, birdY)

        val left = (birdX - birdSize / 2f).toInt()
        val top = (birdY - birdSize / 2f).toInt()
        val right = (birdX + birdSize / 2f).toInt()
        val bottom = (birdY + birdSize / 2f).toInt()

        birdDrawable.setBounds(left, top, right, bottom)
        birdDrawable.draw(canvas)

        canvas.restore()
    }

    private fun drawPipes(canvas: Canvas) {
        for (pipe in pipes) {
            paint.color = pipeColor
            val topRect = RectF(pipe.x, 0f, pipe.x + pipeWidth, pipe.gapTop)
            val bottomRect = RectF(
                pipe.x,
                pipe.gapTop + pipe.gapHeight,
                pipe.x + pipeWidth,
                groundTop
            )

            canvas.drawRect(topRect, paint)
            canvas.drawRect(bottomRect, paint)

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 6f
            paint.color = pipeBorderColor
            canvas.drawRect(topRect, paint)
            canvas.drawRect(bottomRect, paint)
            paint.style = Paint.Style.FILL
        }
    }

    private fun drawScore(canvas: Canvas) {
        canvas.drawText(score.toString(), screenW / 2f, 120f, textPaint)
    }

    private fun drawStartHint(canvas: Canvas) {
        canvas.drawText("Tap to Start", screenW / 2f, screenH * 0.24f, hintPaint)
    }

    private fun drawGameOver(canvas: Canvas) {
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(180, 0, 0, 0)
        }

        val left = screenW * 0.18f
        val top = screenH * 0.28f
        val right = screenW * 0.82f
        val bottom = screenH * 0.52f

        canvas.drawRoundRect(RectF(left, top, right, bottom), 24f, 24f, boxPaint)

        canvas.drawText("Game Over", screenW / 2f, top + 80f, overPaint)
        canvas.drawText("Score: $score", screenW / 2f, top + 145f, smallPaint)
        canvas.drawText("Tap to Restart", screenW / 2f, top + 205f, smallPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            if (gameOver) {
                setupGame()
                return true
            }

            started = true
            velocity = jumpForce
            return true
        }
        return super.onTouchEvent(event)
    }
}