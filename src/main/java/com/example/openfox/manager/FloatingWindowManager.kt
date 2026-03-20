package com.example.openfox.manager

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import android.view.animation.RotateAnimation
import android.widget.ImageView
import com.example.openfox.MainActivity
import com.example.openfox.R
import com.example.openfox.tts.XunFeiTTS

/**
 * 悬浮窗管理器
 *
 * 核心功能：
 * 1. 创建/销毁悬浮窗
 * 2. 处理悬浮窗拖拽交互
 * 3. 控制服务启用/停用时的视觉反馈（抖动动画）
 *
 * 权限要求：需要 SYSTEM_ALERT_WINDOW 权限
 */
object FloatingWindowManager {
    private var windowManager: WindowManager? = null
    private var floatingView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    // 服务启用状态（用于控制动画）
    private var isServiceEnabled = false

    private var foxImageView: ImageView? = null
    private var shakeAnimator: RotateAnimation? = null

    // 拖拽状态
    private var isDragging = false
    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f

    /**
     * 检查是否有悬浮窗权限
     * 使用 Settings.canDrawOverlays() 系统 API
     */
    fun canDraw(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    /**
     * 悬浮窗是否正在显示
     */
    fun isShowing(): Boolean {
        return floatingView != null
    }

    /**
     * 服务是否启用
     */
    fun isEnabled(): Boolean = isServiceEnabled

    /**
     * 显示悬浮窗
     * @return 是否成功显示（需要权限）
     */
    fun show(context: Context): Boolean {
        if (floatingView != null) {
            return true
        }

        if (!canDraw(context)) {
            return false
        }

        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val view = LayoutInflater.from(context).inflate(R.layout.float_view, null)

        foxImageView = view.findViewById(R.id.foxImageView)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            // Android 8.0+ 需要 TYPE_APPLICATION_OVERLAY
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            // 不获取焦点，这样点击事件可以传递给下层
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )

        // 初始位置：右上角，y轴偏移200
        params.gravity = Gravity.TOP or Gravity.END
        params.x = 20
        params.y = 200

        // 触摸监听：处理拖拽和点击
        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    isDragging = false
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    // 计算偏移量
                    val deltaX = (event.rawX - initialTouchX).toInt()
                    val deltaY = (event.rawY - initialTouchY).toInt()
                    // 移动超过10像素才算拖拽（避免误触）
                    if (kotlin.math.abs(deltaX) > 10 || kotlin.math.abs(deltaY) > 10) {
                        isDragging = true
                        params.x = initialX - deltaX
                        params.y = initialY + deltaY
                        windowManager?.updateViewLayout(view, params)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    // 如果不是拖拽，则切换服务状态
                    if (!isDragging) {
                        toggleService(context)
                    }
                    isDragging = false
                    true
                }
                else -> false
            }
        }

        // 添加悬浮窗到窗口管理器
        wm.addView(view, params)

        windowManager = wm
        floatingView = view
        layoutParams = params

        // 如果服务已启用，开始抖动动画
        if (isServiceEnabled) {
            startShakeAnimation()
        }

        return true
    }

    /**
     * 隐藏悬浮窗
     */
    fun hide() {
        stopShakeAnimation()
        // 隐藏时停止语音播报
        XunFeiTTS.stop()

        floatingView?.let { view ->
            windowManager?.removeView(view)
        }

        floatingView = null
        windowManager = null
        layoutParams = null
        foxImageView = null
    }

    /**
     * 设置服务启用状态
     * @param enabled true=启用（显示抖动动画），false=停用（停止动画）
     */
    fun setEnabled(context: Context, enabled: Boolean) {
        isServiceEnabled = enabled
        updateVisualState()
    }

    /**
     * 切换服务状态（点击悬浮窗时调用）
     */
    private fun isAppInForeground(context: Context): Boolean {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val packageName = context.packageName
        val appProcesses = activityManager.runningAppProcesses ?: return false
        return appProcesses.any { processInfo ->
            processInfo.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND &&
            processInfo.processName == packageName
        }
    }

    private fun toggleService(context: Context) {
        if (isAppInForeground(context)) {
            return
        }
        val intent = Intent(context, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    /**
     * 根据服务运行状态更新视觉状态
     */
    private fun updateVisualState() {
        if (AppState.isServiceRunning.value) {
            startShakeAnimation()
        } else {
            stopShakeAnimation()
        }
    }

    /**
     * 启动狐狸图标抖动动画
     * 通过旋转动画实现左右摇摆效果
     */
    private fun startShakeAnimation() {
        stopShakeAnimation()

        foxImageView?.let { imageView ->
            shakeAnimator = RotateAnimation(
                -5f,
                5f,
                RotateAnimation.RELATIVE_TO_SELF, 0.5f,
                RotateAnimation.RELATIVE_TO_SELF, 0.5f
            ).apply {
                duration = 500
                repeatMode = RotateAnimation.REVERSE
                repeatCount = RotateAnimation.INFINITE
                interpolator = LinearInterpolator()
                fillAfter = true
            }

            imageView.startAnimation(shakeAnimator)
        }
    }

    /**
     * 停止抖动动画
     */
    private fun stopShakeAnimation() {
        shakeAnimator?.cancel()
        shakeAnimator = null
        foxImageView?.clearAnimation()
    }
}
