package com.iraqi.keyboard

import android.content.Intent
import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class IraqiKeyboardService : InputMethodService() {

    private var speechRecognizer: SpeechRecognizer? = null
    private lateinit var micButton: Button
    private lateinit var statusText: TextView
    private var isListening = false

    override fun onCreateInputView(): View {
        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#181818"))
            setPadding(16, 20, 16, 20)
        }

        statusText = TextView(this).apply {
            text = "اضغط على اللاقطة واحجي باللهجة العراقية"
            setTextColor(Color.parseColor("#00E676"))
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 16)
        }
        mainLayout.addView(statusText)

        micButton = Button(this).apply {
            text = "🎙️ اضغط واحجي عراقي"
            textSize = 18f
            setBackgroundColor(Color.parseColor("#00E676"))
            setTextColor(Color.BLACK)
            setPadding(0, 35, 0, 35)
            setOnClickListener { toggleVoiceRecognition() }
        }
        mainLayout.addView(micButton)

        val quickWordsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 16, 0, 8)
        }
        val quickWords = listOf("احبج", "شلونج", "كلبي", "هيج", "هواي")
        for (word in quickWords) {
            val btn = Button(this).apply {
                text = word
                textSize = 15f
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#2C2C2C"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(4, 0, 4, 0)
                }
                setOnClickListener {
                    currentInputConnection?.commitText("$word ", 1)
                }
            }
            quickWordsRow.addView(btn)
        }
        mainLayout.addView(quickWordsRow)

        val controlRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 8, 0, 0)
        }

        val switchBtn = Button(this).apply {
            text = "🌐"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#333333"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(4, 0, 4, 0) }
            setOnClickListener {
                val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showInputMethodPicker()
            }
        }

        val spaceBtn = Button(this).apply {
            text = "مسافة"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#333333"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2.5f).apply { setMargins(4, 0, 4, 0) }
            setOnClickListener { currentInputConnection?.commitText(" ", 1) }
        }

        val deleteBtn = Button(this).apply {
            text = "⌫"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#B71C1C"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(4, 0, 4, 0) }
            setOnClickListener { currentInputConnection?.deleteSurroundingText(1, 0) }
        }

        val enterBtn = Button(this).apply {
            text = "إرسال ↵"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#2979FF"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.5f).apply { setMargins(4, 0, 4, 0) }
            setOnClickListener { sendDefaultEditorAction(true) }
        }

        controlRow.addView(switchBtn)
        controlRow.addView(spaceBtn)
        controlRow.addView(deleteBtn)
        controlRow.addView(enterBtn)
        mainLayout.addView(controlRow)

        setupSpeechRecognizer()
        return mainLayout
    }

    private fun setupSpeechRecognizer() {
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                micButton.text = "🛑 جاري الاستماع... احجي هسة"
                micButton.setBackgroundColor(Color.parseColor("#FF1744"))
                micButton.setTextColor(Color.WHITE)
                statusText.text = "اسمعك... تكلم باللهجة العراقية"
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                resetMicButton()
            }

            override fun onError(error: Int) {
                statusText.text = "تأكد من النت وصلاحية المايكروفون"
                resetMicButton()
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val iraqiText = convertToIraqiDialect(matches)
                    currentInputConnection?.commitText("$iraqiText ", 1)
                    statusText.text = "✅ تم الكتابة باللهجة العراقية"
                }
                resetMicButton()
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun toggleVoiceRecognition() {
        if (isListening) {
            speechRecognizer?.stopListening()
            resetMicButton()
        } else {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-IQ")
            }
            speechRecognizer?.startListening(intent)
        }
    }

    private fun resetMicButton() {
        isListening = false
        micButton.text = "🎙️ اضغط واحجي عراقي"
        micButton.setBackgroundColor(Color.parseColor("#00E676"))
        micButton.setTextColor(Color.BLACK)
    }

    private fun convertToIraqiDialect(text: String): String {
        var fixed = text
        fixed = fixed.replace(Regex("أحبش|احبش|أحبك"), "احبج")
        fixed = fixed.replace(Regex("شلونش|شلونك"), "شلونج")
        fixed = fixed.replace(Regex("شخبارش|شخبارك|أخبارش"), "شخبارج")
        fixed = fixed.replace(Regex("مشتاقلش|مشتاقلك"), "مشتاقلج")
        fixed = fixed.replace(Regex("فديتش|فديتك"), "فديتج")
        fixed = fixed.replace(Regex("عمرش|عمرك"), "عمرج")
        fixed = fixed.replace(Regex("حياتش|حياتك"), "حياتج")
        fixed = fixed.replace(Regex("بيش|بيك"), "بيج")
        fixed = fixed.replace(Regex("وياش|وياك"), "وياج")
        fixed = fixed.replace(Regex("عندش|عندك"), "عندج")

        fixed = fixed.replace("قلبي", "كلبي")
        fixed = fixed.replace("قلب", "كلب")
        fixed = fixed.replace("قاعد", "كاعد")
        fixed = fixed.replace("قول", "كول")
        fixed = fixed.replace("قالي", "كالي")
        fixed = fixed.replace("قدام", "كدام")
        fixed = fixed.replace("قمر", "كمر")
        fixed = fixed.replace("قليل", "كليل")

        fixed = fixed.replace(Regex("هيك|هكذا|هيجي"), "هيج")
        fixed = fixed.replace(Regex("كثير|جداً|وايد"), "هواي")
        fixed = fixed.replace(Regex("أحاديث|كلام|قصص"), "سوالف")
        fixed = fixed.replace(Regex("الآن|هسه"), "هسة")
        fixed = fixed.replace(Regex("متى"), "شوكت")
        fixed = fixed.replace(Regex("ماذا"), "شنو")

        return fixed
    }

    override fun onDestroy() {
        super.onDestroy()
        speechRecognizer?.destroy()
    }
}
