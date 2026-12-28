package ir.nova.amar

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.MediaStore
import android.speech.RecognizerIntent
import android.text.InputType
import java.text.DecimalFormat

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("amar_data", MODE_PRIVATE) }
    private val headers = mutableListOf("ردیف", "شرح", "تعداد", "مبلغ")
    private val rows = mutableListOf<MutableList<String>>()
    private lateinit var table: LinearLayout
    private lateinit var root: LinearLayout
    private lateinit var sumRail: LinearLayout
    private lateinit var grandTotalView: TextView
    private var isEnglish = false
    private val fmt = DecimalFormat("#,##0.##")
    private var pendingCsv = ""
    private var selectedRow = 0
    private var selectedColumn = 1
    private var revealLeftAfterRender = false
    private val pages = mutableListOf("تسلیحات", "تجهیزات", "بقیه اموال")
    private var activePage = "تسلیحات"
    private var searchQuery = ""
    private var activeVoiceCell: EditText? = null
    private val themeNames = listOf("معمولی", "مدرن", "پیشرفته", "طلایی", "تیره", "آبی سازمانی")
    private fun themePalette(): IntArray = when (prefs.getString("app_theme", "معمولی")) {
        "مدرن" -> intArrayOf(Color.rgb(241, 245, 249), Color.WHITE, Color.rgb(14, 116, 144), Color.rgb(30, 41, 59), Color.rgb(226, 238, 242))
        "پیشرفته" -> intArrayOf(Color.rgb(232, 237, 245), Color.rgb(250, 252, 255), Color.rgb(49, 64, 112), Color.rgb(30, 39, 62), Color.rgb(222, 229, 241))
        "طلایی" -> intArrayOf(Color.rgb(249, 244, 230), Color.rgb(255, 252, 242), Color.rgb(164, 119, 32), Color.rgb(69, 54, 29), Color.rgb(241, 229, 195))
        "تیره" -> intArrayOf(Color.rgb(28, 32, 40), Color.rgb(43, 48, 58), Color.rgb(105, 143, 220), Color.rgb(242, 244, 248), Color.rgb(55, 61, 73))
        "آبی سازمانی" -> intArrayOf(Color.rgb(229, 239, 249), Color.WHITE, Color.rgb(24, 78, 140), Color.rgb(25, 45, 68), Color.rgb(213, 229, 244))
        else -> intArrayOf(Color.rgb(234, 223, 217), Color.rgb(245, 236, 229), Color.rgb(53, 74, 162), Color.rgb(48, 42, 38), Color.rgb(242, 233, 225))
    }
    private fun chooseAppTheme() {
        val current = prefs.getString("app_theme", "معمولی")
        val options = themeNames.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(if (isEnglish) "Choose app appearance" else "انتخاب ظاهر برنامه")
            .setSingleChoiceItems(options, themeNames.indexOf(current).coerceAtLeast(0)) { dialog, which ->
                prefs.edit().putString("app_theme", themeNames[which]).apply()
                dialog.dismiss()
                renderScreen()
            }
            .setNegativeButton(if (isEnglish) "Cancel" else "انصراف", null)
            .show()
    }
    private var searchEditText: EditText? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isEnglish = prefs.getBoolean("english", false)
        val savedPages = prefs.getString("page_names", null)
        if (!savedPages.isNullOrBlank()) {
            pages.clear()
            pages.addAll(savedPages.split("\u001f").filter { it.isNotBlank() })
        }
        activePage = prefs.getString("active_page", "تسلیحات") ?: "تسلیحات"
        if (activePage !in pages) activePage = pages.first()
        load()

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 12, 12, 12)
            setBackgroundColor(themePalette()[0])
        }

        val title = TextView(this).apply {
            textSize = 23f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(themePalette()[3])
            setPadding(4, 12, 4, 16)
        }
        root.addView(title)

        val languageBar = LinearLayout(this).apply { gravity = Gravity.CENTER }
        button(languageBar, if (isEnglish) "فارسی" else "English") {
            isEnglish = !isEnglish
            prefs.edit().putBoolean("english", isEnglish).apply()
            renderScreen()
        }
        root.addView(languageBar)

        val pageBar = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        root.addView(pageBar)

        val searchBar = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; orientation = LinearLayout.VERTICAL }
        val searchInput = EditText(this).apply {
            hint = if (isEnglish) "Search all columns..." else "جستجو در همه ستون‌ها..."
            setSingleLine(true)
            textSize = 14f
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setText(searchQuery)
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    searchQuery = s?.toString().orEmpty()
                    renderTable()
                }
                override fun afterTextChanged(s: android.text.Editable?) {}
            })
        }
        searchEditText = searchInput
        searchBar.addView(searchInput, LinearLayout.LayoutParams(-1, dp(48)))
        root.addView(searchBar)

        val actions = LinearLayout(this).apply { gravity = Gravity.CENTER }
        root.addView(actions)

        val formulaBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setPadding(0, dp(3), 0, dp(3))
        }
        root.addView(formulaBar, LinearLayout.LayoutParams(-1, dp(92)))

        val verticalScroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = true
        }
        table = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        verticalScroll.addView(table, android.widget.FrameLayout.LayoutParams(-1, -2))
        root.addView(verticalScroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val bottom = LinearLayout(this).apply { gravity = Gravity.CENTER }
        root.addView(bottom)

        setContentView(root)
        renderScreen()
    }

    private fun renderScreen() {
        val direction = if (isEnglish) View.LAYOUT_DIRECTION_LTR else View.LAYOUT_DIRECTION_RTL
        root.layoutDirection = direction
        root.getChildAt(0).let { titleView ->
            (titleView as TextView).text = "آمار"
        }

        val languageBar = root.getChildAt(1) as LinearLayout
        languageBar.removeAllViews()
        button(languageBar, if (isEnglish) "فارسی" else "English") {
            isEnglish = !isEnglish
            prefs.edit().putBoolean("english", isEnglish).apply()
            renderScreen()
        }

        val pageBar = root.getChildAt(2) as LinearLayout
        pageBar.removeAllViews()
        pages.forEach { page ->
            val tab = Button(this).apply {
                text = if (isEnglish) when (page) {
                    "تسلیحات" -> "Weapons"
                    "تجهیزات" -> "Equipment"
                    else -> "Other Assets"
                } else page
                textSize = 11f
                isAllCaps = false
                setTextColor(if (activePage == page) Color.WHITE else themePalette()[3])
                setBackgroundColor(if (activePage == page) themePalette()[2] else themePalette()[1])
                setOnClickListener {
                    if (activePage != page) {
                        save()
                        activePage = page
                        prefs.edit().putString("active_page", activePage).apply()
                        load()
                        renderScreen()
                    }
                }
            }
            pageBar.addView(tab, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(2), dp(3), dp(2), dp(5)) })
        }
        button(pageBar, if (isEnglish) "+ Page" else "＋ صفحه") {
            editTextDialog("نام صفحه جدید", "") { value ->
                val name = value.trim()
                if (name.isNotEmpty() && name !in pages) {
                    pages.add(name); activePage = name
                    prefs.edit().putString("active_page", activePage).putString("page_names", pages.joinToString("\u001f")).apply()
                    load(); renderScreen()
                }
            }
        }
        button(pageBar, if (isEnglish) "Rename" else "تغییر نام") {
            editTextDialog("تغییر نام صفحه", activePage) { value ->
                val name = value.trim()
                if (name.isNotEmpty() && name !in pages) {
                    pages[pages.indexOf(activePage)] = name; activePage = name
                    prefs.edit().putString("active_page", activePage).putString("page_names", pages.joinToString("\u001f")).apply()
                    renderScreen()
                }
            }
        }
        button(pageBar, if (isEnglish) "Delete" else "حذف صفحه") {
            if (pages.size <= 1) Toast.makeText(this, "حداقل یک صفحه باید باقی بماند", Toast.LENGTH_SHORT).show()
            else AlertDialog.Builder(this).setMessage("صفحه «$activePage» حذف شود؟")
                .setNegativeButton("انصراف", null).setPositiveButton("حذف") { _, _ ->
                    pages.remove(activePage); activePage = pages.first()
                    prefs.edit().putString("active_page", activePage).putString("page_names", pages.joinToString("\u001f")).apply()
                    load(); renderScreen()
                }.show()
        }

        val searchBar = root.getChildAt(3) as LinearLayout
        searchBar.removeAllViews()
        val subjectInput = EditText(this).apply {
            hint = if (isEnglish) "Table subject / title" else "موضوع / عنوان جدول"
            setSingleLine(true)
            textSize = 17f
            setText(prefs.getString(subjectKey(activePage), "فهرست " + activePage))
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setBackgroundColor(themePalette()[1])
            setTextColor(themePalette()[3])
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { prefs.edit().putString(subjectKey(activePage), s?.toString().orEmpty()).apply() }
                override fun afterTextChanged(s: android.text.Editable?) {}
            })
        }
        searchBar.addView(subjectInput, LinearLayout.LayoutParams(-1, dp(48)))
        val searchInput = EditText(this).apply {
            hint = if (isEnglish) "Search all columns..." else "جستجو در همه ستون‌ها..."
            setSingleLine(true)
            textSize = 14f
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setText(searchQuery)
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    searchQuery = s?.toString().orEmpty()
                    renderTable()
                }
                override fun afterTextChanged(s: android.text.Editable?) {}
            })
        }
        searchBar.addView(searchInput, LinearLayout.LayoutParams(-1, dp(48)))

        val actions = root.getChildAt(4) as LinearLayout
        actions.removeAllViews()
        button(actions, if (isEnglish) "Voice Search" else "🎙 جستجوی صوتی") { startVoiceSearch() }
        button(actions, if (isEnglish) "Voice Type" else "🎙 تایپ صوتی") {
            if (activeVoiceCell == null) Toast.makeText(this, "ابتدا یک سلول را انتخاب کنید", Toast.LENGTH_SHORT).show()
            else startVoiceInput()
        }
        button(actions, if (isEnglish) "+ Row" else "＋ ردیف") {
            val newRow = MutableList(headers.size) { "" }
            if (newRow.isNotEmpty()) newRow[0] = (rows.size + 1).toString()
            rows.add(newRow)
            selectedRow = rows.lastIndex
            save()
            renderTable()
        }
        button(actions, if (isEnglish) "+ Column" else "＋ ستون") {
            val newIndex = headers.size
            headers.add(if (isEnglish) "Column " + (newIndex + 1) else "ستون " + newIndex)
            rows.forEach { it.add("") }
            selectedColumn = newIndex
            revealLeftAfterRender = true
            save()
            renderTable()
        }
        button(actions, if (isEnglish) "− Row" else "− ردیف") {
            if (rows.size > 1) rows.removeAt(selectedRow.coerceIn(0, rows.lastIndex))
            renumberRows()
            selectedRow = selectedRow.coerceAtMost(rows.lastIndex).coerceAtLeast(0)
            save()
            renderTable()
        }
        button(actions, if (isEnglish) "− Column" else "− ستون") {
            if (headers.size > 1) {
                val removeAt = selectedColumn.coerceIn(1, headers.lastIndex)
                headers.removeAt(removeAt)
                rows.forEach { if (removeAt < it.size) it.removeAt(removeAt) }
                selectedColumn = (removeAt - 1).coerceAtLeast(1)
                save()
                renderTable()
            }
        }

        val formulaBar = root.getChildAt(5) as LinearLayout
        formulaBar.removeAllViews()
        formulaBar.orientation = LinearLayout.VERTICAL
        val calculatorInput = EditText(this).apply {
            hint = if (isEnglish) "Enter calculation, e.g. 12+5*2" else "عبارت محاسباتی را وارد کنید؛ مثال: ۱۲+۵×۲"
            setSingleLine(true)
            textSize = 15f
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), 0, dp(10), 0)
        }
        formulaBar.addView(calculatorInput, LinearLayout.LayoutParams(-1, dp(44)))
        val calculatorActions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        listOf("+" to "+", "−" to "-", "×" to "*", "÷" to "/", "(" to "(", ")" to ")").forEach { (label, token) ->
            calculatorActions.addView(Button(this).apply {
                text = label
                textSize = 15f
                isAllCaps = false
                minWidth = dp(38)
                setPadding(0, 0, 0, 0)
                setOnClickListener {
                    val at = calculatorInput.selectionStart.coerceAtLeast(0)
                    calculatorInput.text.replace(at, calculatorInput.selectionEnd.coerceAtLeast(at), token)
                    calculatorInput.requestFocus()
                }
            }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { setMargins(dp(2), 0, dp(2), 0) })
        }
        calculatorActions.addView(Button(this).apply {
            text = if (isEnglish) "Put answer in cell" else "ثبت پاسخ در جدول"
            textSize = 10f
            isAllCaps = false
            setOnClickListener { putCalculationResult(calculatorInput.text.toString()) }
        }, LinearLayout.LayoutParams(0, dp(42), 1.6f))
        formulaBar.addView(calculatorActions, LinearLayout.LayoutParams(-1, dp(44)))

        val bottom = root.getChildAt(7) as LinearLayout
        bottom.removeAllViews()
        button(bottom, if (isEnglish) "Export CSV (Excel)" else "خروجی CSV (قابل باز شدن در اکسل)") { exportCsv() }
        button(bottom, if (isEnglish) "Share Image" else "تصویر و اشتراک") { exportImage() }
        button(bottom, if (isEnglish) "Save Full Table to Gallery" else "ذخیره کامل جدول در گالری") { saveFullTableToGallery() }
        button(bottom, if (isEnglish) "Appearance" else "ظاهر برنامه") { chooseAppTheme() }
        button(bottom, if (isEnglish) "Table Color" else "رنگ جدول") { chooseColor("table_color") { renderTable() } }
        renderTable()
    }

    private fun button(parent: LinearLayout, label: String, action: () -> Unit) {
        val key = "button_label_" + label
        parent.addView(Button(this).apply {
            text = prefs.getString(key, label)
            setTextColor(themePalette()[3])
            backgroundTintList = android.content.res.ColorStateList.valueOf(themePalette()[1])
            textSize = 10f
            setOnClickListener { action() }
            setOnLongClickListener {
                editTextDialog(if (isEnglish) "Edit button label" else "ویرایش عنوان دکمه", text.toString()) { value ->
                    prefs.edit().putString(key, value).apply()
                    text = value
                }
                true
            }
        }, LinearLayout.LayoutParams(0, -2, 1f))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun cellParams(width: Int, height: Int) =
        LinearLayout.LayoutParams(width, height).apply { setMargins(1, 1, 1, 1) }

    private fun header(s: String, index: Int) = EditText(this).apply {
        setText(s)
        setSingleLine(true)
        isFocusable = true
        isFocusableInTouchMode = true
        isClickable = true
        gravity = Gravity.CENTER
        textSize = 13f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.WHITE)
        setHintTextColor(Color.LTGRAY)
        setBackgroundColor(prefs.getInt("column_color_$index", Color.rgb(53, 74, 162)))
        setPadding(6, 12, 6, 12)
        inputType = InputType.TYPE_CLASS_TEXT
        setOnClickListener { selectedColumn = index }
        setOnLongClickListener {
            chooseColor("column_color_$index") { renderTable() }
            true
        }
        addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (index in headers.indices) { headers[index] = s.toString(); save() }
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
    }


    private fun chooseColor(key: String, onChanged: () -> Unit) {
        val labels = if (isEnglish)
            arrayOf("White", "Light gray", "Light blue", "Blue", "Light green", "Green", "Light yellow", "Yellow", "Pink", "Purple", "Dark navy", "Reset")
        else
            arrayOf("سفید", "خاکستری روشن", "آبی روشن", "آبی", "سبز روشن", "سبز", "زرد روشن", "زرد", "صورتی", "بنفش", "سرمه‌ای", "بازگشت به رنگ پیش‌فرض")
        val colors = intArrayOf(
            Color.WHITE, Color.rgb(238, 238, 238), Color.rgb(210, 230, 250),
            Color.rgb(90, 150, 220), Color.rgb(215, 240, 220), Color.rgb(90, 170, 115),
            Color.rgb(255, 248, 200), Color.rgb(245, 210, 90), Color.rgb(250, 215, 225),
            Color.rgb(190, 160, 220), Color.rgb(37, 64, 91), Color.TRANSPARENT
        )
        AlertDialog.Builder(this)
            .setTitle(if (isEnglish) "Choose a color" else "انتخاب رنگ")
            .setItems(labels) { _, which ->
                if (which == colors.lastIndex) prefs.edit().remove(key).apply()
                else prefs.edit().putInt(key, colors[which]).apply()
                onChanged()
            }
            .setNegativeButton(if (isEnglish) "Cancel" else "انصراف", null)
            .show()
    }

    private fun editTextDialog(title: String, initial: String, onSave: (String) -> Unit) {
        val input = EditText(this).apply { setText(initial); setSelection(text.length) }
        AlertDialog.Builder(this).setTitle(title).setView(input)
            .setNegativeButton(if (isEnglish) "Cancel" else "انصراف", null)
            .setPositiveButton(if (isEnglish) "Save" else "ذخیره") { _, _ -> onSave(input.text.toString()) }
            .show()
    }

    private fun shownHeader(value: String): String {
        if (!isEnglish) return value
        return when (value) {
            "شرح" -> "Description"
            "تعداد" -> "Quantity"
            "مبلغ" -> "Amount"
            "مغایرت‌گیری" -> "Discrepancy"
            else -> if (value.startsWith("ستون ")) "Column " + value.removePrefix("ستون ") else value
        }
    }

    private fun renderTable() {
        table.removeAllViews()
        table.orientation = LinearLayout.VERTICAL
        table.layoutDirection = View.LAYOUT_DIRECTION_LTR
        table.setBackgroundColor(prefs.getInt("table_color", themePalette()[4]))
        val query = searchQuery.trim()
        val visibleRows = rows.indices.filter { ri ->
            query.isEmpty() || rows[ri].any { it.contains(query, ignoreCase = true) }
        }

        // Fixed rails: row numbers on the physical right, row sums on the physical left.
        // One shared horizontal scroller keeps every header and cell aligned.
        val railWidth = dp(70)
        val cellWidth = dp(116)
        val headerHeight = dp(50)
        val rowHeight = dp(48)

        val body = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            gravity = Gravity.TOP
        }

        sumRail = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        val totalHeader = TextView(this).apply {
            text = prefs.getString("row_total_label", if (isEnglish) "Row Total" else "جمع ردیف")
            gravity = Gravity.CENTER
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setBackgroundColor(prefs.getInt("row_total_color", Color.rgb(37, 64, 91)))
            setPadding(4, 8, 4, 8)
            setOnLongClickListener {
                editTextDialog(if (isEnglish) "Edit row total heading" else "ویرایش عنوان جمع ردیف", text.toString()) { value ->
                    prefs.edit().putString("row_total_label", value).apply()
                    text = value
                }
                true
            }
            setOnClickListener { chooseColor("row_total_color") { renderTable() } }
        }
        sumRail.addView(totalHeader, cellParams(railWidth, headerHeight))
        visibleRows.forEach { ri ->
            val sumCell = TextView(this).apply {
                gravity = Gravity.CENTER
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.rgb(20, 92, 70))
                setBackgroundColor(prefs.getInt("row_sum_color_$ri", Color.rgb(220, 236, 227)))
                setPadding(3, 6, 3, 6)
                setOnLongClickListener {
                    chooseColor("row_sum_color_$ri") { renderTable() }
                    true
                }
            }
            sumRail.addView(sumCell, cellParams(railWidth, rowHeight))
        }

        val serialRail = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        serialRail.addView(header(shownHeader(headers[0]), 0), cellParams(railWidth, headerHeight))
        visibleRows.forEach { ri ->
            val row = rows[ri]
            val serialEdit = EditText(this).apply {
                setSingleLine(true)
                gravity = Gravity.CENTER
                textSize = 14f
                setTextColor(Color.rgb(35, 45, 55))
                inputType = InputType.TYPE_CLASS_TEXT
                setText(row.getOrElse(0) { (ri + 1).toString() })
                setPadding(3, 5, 3, 5)
                setBackgroundColor(prefs.getInt("serial_color_$ri", prefs.getInt("row_color_$ri", Color.rgb(245, 236, 229))))
                setOnClickListener { selectedRow = ri; selectedColumn = 0 }
                setOnFocusChangeListener { _, focused ->
                    if (focused) { selectedRow = ri; selectedColumn = 0 }
                }
                setOnLongClickListener {
                    chooseColor("row_color_$ri") { renderTable() }
                    true
                }
                addTextChangedListener(object : android.text.TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                        if (ri < rows.size && rows[ri].isNotEmpty()) {
                            rows[ri][0] = s.toString()
                            save()
                        }
                    }
                    override fun afterTextChanged(s: android.text.Editable?) {}
                })
            }
            val serialBox = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                layoutDirection = View.LAYOUT_DIRECTION_LTR
                addView(serialEdit, LinearLayout.LayoutParams(0, -1, 1f))
                addView(Button(this@MainActivity).apply {
                    text = "×"
                    textSize = 12f
                    minWidth = dp(25)
                    setPadding(0, 0, 0, 0)
                    setOnClickListener { deleteRow(ri) }
                }, LinearLayout.LayoutParams(dp(25), -1))
            }
            serialRail.addView(serialBox, cellParams(railWidth, rowHeight))
        }

        val dataScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = true
            isFillViewport = false
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setBackgroundColor(prefs.getInt("table_color", themePalette()[4]))
        }
        val dataContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        // Physical order is reversed: column 1 is next to the fixed number rail,
        // and every newly appended column appears at the far left.
        headers.indices.filter { it > 0 }.toList().asReversed().forEach { ci ->
            val headerBox = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_LTR
                addView(header(shownHeader(headers[ci]), ci), LinearLayout.LayoutParams(0, -1, 1f))
                addView(Button(this@MainActivity).apply {
                    text = "×"
                    textSize = 12f
                    minWidth = dp(25)
                    setPadding(0, 0, 0, 0)
                    setOnClickListener { deleteColumn(ci) }
                }, LinearLayout.LayoutParams(dp(25), -1))
            }
            headerRow.addView(headerBox, cellParams(cellWidth, headerHeight))
        }
        dataContent.addView(headerRow, LinearLayout.LayoutParams(-2, headerHeight))

        visibleRows.forEach { ri ->
            val row = rows[ri]
            val dataRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_LTR
                setBackgroundColor(prefs.getInt("row_color_$ri", Color.rgb(238, 190, 55)))
            }
            headers.indices.filter { it > 0 }.toList().asReversed().forEach { ci ->
                val cellBox = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutDirection = View.LAYOUT_DIRECTION_LTR
                    setBackgroundColor(prefs.getInt("cell_color_" + ri + "_" + ci,
                        prefs.getInt("column_color_" + ci, prefs.getInt("row_color_" + ri,
                            if (ri % 2 == 0) Color.rgb(248, 240, 233) else Color.rgb(245, 238, 220)))))
                }
                val edit = EditText(this).apply {
                    setSingleLine(true)
                    gravity = Gravity.CENTER
                    textSize = 14f
                    setText(row.getOrElse(ci) { "" })
                    inputType = InputType.TYPE_CLASS_TEXT
                    setPadding(3, 5, 3, 5)
                    isFocusable = true
                    isFocusableInTouchMode = true
                    isClickable = true
                    setOnClickListener { selectedRow = ri; selectedColumn = ci; activeVoiceCell = this }
                    setOnFocusChangeListener { _, focused ->
                        if (focused) { selectedRow = ri; selectedColumn = ci; activeVoiceCell = this }
                    }
                    setOnLongClickListener {
                        chooseColor("cell_color_" + ri + "_" + ci) { renderTable() }
                        true
                    }
                    addTextChangedListener(object : android.text.TextWatcher {
                        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                            if (ri < rows.size && ci < rows[ri].size) {
                                rows[ri][ci] = s.toString()
                                updateTotals()
                                save()
                            }
                        }
                        override fun afterTextChanged(s: android.text.Editable?) {}
                    })
                }
                cellBox.addView(edit, LinearLayout.LayoutParams(0, -1, 1f))
                dataRow.addView(cellBox, cellParams(cellWidth, rowHeight))
            }
            dataContent.addView(dataRow, LinearLayout.LayoutParams(-2, rowHeight))
        }

        dataScroll.addView(dataContent, android.widget.FrameLayout.LayoutParams(-2, -2))
        body.addView(sumRail, LinearLayout.LayoutParams(railWidth, -2))
        body.addView(dataScroll, LinearLayout.LayoutParams(0, -2, 1f))
        body.addView(serialRail, LinearLayout.LayoutParams(railWidth, -2))
        table.addView(body, LinearLayout.LayoutParams(-1, -2))

        grandTotalView = TextView(this).apply {
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            gravity = if (isEnglish) Gravity.RIGHT or Gravity.CENTER_VERTICAL else Gravity.LEFT or Gravity.CENTER_VERTICAL
            setTextColor(Color.rgb(25, 48, 75))
            setBackgroundColor(prefs.getInt("table_color", Color.rgb(242, 237, 228)))
            setPadding(12, 14, 12, 14)
        }
        table.addView(grandTotalView, LinearLayout.LayoutParams(-1, -2))
        updateTotals()

        dataScroll.post {
            val maxScroll = (dataContent.measuredWidth - dataScroll.width).coerceAtLeast(0)
            dataScroll.scrollTo(if (revealLeftAfterRender) 0 else maxScroll, 0)
            revealLeftAfterRender = false
        }
    }

    // Convert Persian/Arabic digits and display operators to parser-friendly text.
    private fun normalizedExpression(raw: String): String = buildString {
        raw.trim().forEach { ch ->
            when {
                Character.digit(ch, 10) in 0..9 -> append(Character.digit(ch, 10))
                ch == '.' || ch == '٫' -> append('.')
                ch == '-' || ch == '−' || ch == '+' || ch == '*' || ch == '×' || ch == '/' || ch == '÷' || ch == '(' || ch == ')' ->
                    append(when (ch) { '×' -> '*'; '÷' -> '/'; '−' -> '-'; else -> ch })
                ch == ',' || ch == '٬' || ch == ' ' || ch.code == 160 -> Unit
                else -> Unit
            }
        }
    }

    private fun numericValue(raw: String): Double {
        val value = normalizedExpression(raw).removePrefix("=")
        return runCatching {
            if (value.isEmpty()) 0.0 else ArithmeticParser(value).parse()
        }.getOrDefault(0.0)
    }

    private fun putCalculationResult(raw: String) {
        if (selectedRow !in rows.indices || selectedColumn !in 1 until headers.size) {
            Toast.makeText(this, if (isEnglish) "Select a destination cell in the table first" else "ابتدا سلول مقصد را در جدول انتخاب کنید", Toast.LENGTH_LONG).show()
            return
        }
        val expression = normalizedExpression(raw).removePrefix("=")
        val result = runCatching { ArithmeticParser(expression).parse() }.getOrNull()
        if (result == null) {
            Toast.makeText(this, if (isEnglish) "Invalid calculation. Check the numbers and operators." else "عبارت محاسباتی نامعتبر است؛ اعداد و عملگرها را بررسی کنید.", Toast.LENGTH_LONG).show()
            return
        }
        val answer = if (result % 1.0 == 0.0) result.toLong().toString() else fmt.format(result)
        rows[selectedRow][selectedColumn] = answer
        save()
        renderTable()
        Toast.makeText(this, (if (isEnglish) "Answer saved: " else "پاسخ در جدول ثبت شد: ") + answer, Toast.LENGTH_SHORT).show()
    }

    private class ArithmeticParser(private val source: String) {
        private val tokens = Regex("""(?:\d+(?:\.\d*)?|\.\d+)|[()+*/-]""")
            .findAll(source).map { it.value }.toList()
        private var position = 0
        fun parse(): Double {
            require(tokens.isNotEmpty())
            val value = expression()
            require(position == tokens.size && value.isFinite())
            return value
        }
        private fun expression(): Double {
            var value = term()
            while (peek() == "+" || peek() == "-") {
                val op = tokens[position++]
                val right = term()
                value = if (op == "+") value + right else value - right
            }
            return value
        }
        private fun term(): Double {
            var value = factor()
            while (peek() == "*" || peek() == "/") {
                val op = tokens[position++]
                val right = factor()
                require(op != "/" || right != 0.0)
                value = if (op == "*") value * right else value / right
            }
            return value
        }
        private fun factor(): Double {
            if (peek() == "-") { position++; return -factor() }
            if (peek() == "+") { position++; return factor() }
            if (peek() == "(") {
                position++
                val value = expression()
                require(peek() == ")")
                position++
                return value
            }
            return (tokens.getOrNull(position++) ?: error("Missing number")).toDouble()
        }
        private fun peek(): String? = tokens.getOrNull(position)
    }

    private fun rowTotal(row: List<String>): Double =
        row.drop(1).sumOf { numericValue(it) }

    private fun updateTotals() {
        val query = searchQuery.trim()
        val visibleRows = rows.indices.filter { ri ->
            query.isEmpty() || rows[ri].any { it.contains(query, ignoreCase = true) }
        }
        visibleRows.forEachIndexed { visibleIndex, rowIndex ->
            (sumRail.getChildAt(visibleIndex + 1) as? TextView)?.text =
                fmt.format(rowTotal(rows[rowIndex]))
        }
        val total = visibleRows.sumOf { rowTotal(rows[it]) }
        grandTotalView.text = (if (isEnglish) "Grand Total:  " else "جمع کل:  ") + fmt.format(total)
    }

    private fun renumberRows() {
        rows.forEachIndexed { index, row ->
            if (row.isNotEmpty()) row[0] = (index + 1).toString()
        }
    }

    private fun deleteRow(index: Int) {
        if (index !in rows.indices) return
        rows.removeAt(index)
        renumberRows()
        selectedRow = selectedRow.coerceAtMost(rows.lastIndex).coerceAtLeast(0)
        save()
        renderTable()
    }

    private fun deleteColumn(index: Int) {
        if (index !in headers.indices || headers.size <= 2 || index == 0) {
            Toast.makeText(this, if (isEnglish) "Keep at least one data column" else "حداقل یک ستون اطلاعاتی باید باقی بماند", Toast.LENGTH_SHORT).show()
            return
        }
        headers.removeAt(index)
        rows.forEach { if (index < it.size) it.removeAt(index) }
        selectedColumn = selectedColumn.coerceAtMost(headers.lastIndex).coerceAtLeast(1)
        save()
        renderTable()
    }

    private fun subjectKey(page: String) = "subject_" + page.hashCode()

    private fun pageStorageKey(key: String) = key + "_" + activePage.hashCode()

    private fun save() {
        prefs.edit().putString("page_names", pages.joinToString("\u001f")).apply()
        prefs.edit()
            .putString(pageStorageKey("headers"), headers.joinToString("\u001f"))
            .putString(pageStorageKey("rows"), rows.joinToString("\u001e") { it.joinToString("\u001f") })
            .putBoolean(pageStorageKey("serial_column_migrated"), true)
            .apply()
    }

    private fun load() {
        val storedHeaders = prefs.getString(pageStorageKey("headers"), null)
            ?: if (activePage == "بقیه اموال") prefs.getString("headers", null) else null
        val storedRows = prefs.getString(pageStorageKey("rows"), null)
            ?: if (activePage == "بقیه اموال") prefs.getString("rows", null) else null

        headers.clear()
        if (storedHeaders != null) headers.addAll(storedHeaders.split("\u001f"))
        else headers.addAll(listOf("ردیف", "شرح", "تعداد", "مبلغ", "مغایرت‌گیری"))

        rows.clear()
        if (storedRows != null) {
            storedRows.split("\u001e").filter { it.isNotEmpty() }
                .forEach { rows.add(it.split("\u001f").toMutableList()) }
        }

        if (headers.none { it.replace("‌", "") == "مغایرتگیری" || it == "مغایرت‌گیری" }) {
            headers.add("مغایرت‌گیری")
        }
        if (rows.isEmpty()) repeat(5) { index ->
            rows.add(MutableList(headers.size) { "" }.also { it[0] = (index + 1).toString() })
        }

        if (!prefs.getBoolean(pageStorageKey("serial_column_migrated"), false)) {
            val firstColumnAlreadyNumbers = rows.isNotEmpty() && rows.withIndex().all { indexed ->
                indexed.value.firstOrNull() == (indexed.index + 1).toString()
            }
            if (headers.firstOrNull() != "ردیف" && !firstColumnAlreadyNumbers) {
                headers.add(0, "ردیف")
                rows.forEachIndexed { index, row -> row.add(0, (index + 1).toString()) }
            }
        }
        rows.forEachIndexed { index, row ->
            while (row.size < headers.size) row.add("")
            if (row.isNotEmpty() && row[0].isBlank()) row[0] = (index + 1).toString()
        }
        save()
    }

    private fun exportCsv() {
        val totalLabel = if (isEnglish) "Row Total" else "جمع ردیف"
        val grandLabel = if (isEnglish) "Grand Total" else "جمع کل"
        val outputRows = mutableListOf(headers.map { shownHeader(it) } + totalLabel)
        rows.forEach { row ->
            outputRows.add(row + fmt.format(rowTotal(row)))
        }
        val total = rows.sumOf { row -> rowTotal(row) }
        outputRows.add(listOf(grandLabel, fmt.format(total)))
        pendingCsv = outputRows.joinToString("\n") { line ->
            line.joinToString(",") { "\"" + it.replace("\"", "'") + "\"" }
        }
        startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/csv"
            putExtra(Intent.EXTRA_TITLE, "amar-kontrol-amval.csv")
        }, 10)
    }

    private fun startVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isEnglish) "en-US" else "fa-IR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, if (isEnglish) "Speak search words" else "عبارت جستجو را بگویید")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try { startActivityForResult(intent, 21) }
        catch (_: Exception) { Toast.makeText(this, "تشخیص گفتار در دسترس نیست", Toast.LENGTH_LONG).show() }
    }

    private fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isEnglish) "en-US" else "fa-IR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, if (isEnglish) "Speak to fill this cell" else "متن موردنظر را برای این خانه بگویید")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            startActivityForResult(intent, 20)
        } catch (_: Exception) {
            Toast.makeText(this, if (isEnglish) "Speech recognition is unavailable" else "تشخیص گفتار روی این دستگاه در دسترس نیست", Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("Legacy document picker callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 21 && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                searchQuery = spoken
                renderScreen()
            }
        }
        if (requestCode == 20 && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                activeVoiceCell?.setText(spoken)
                activeVoiceCell?.setSelection(spoken.length)
            }
            activeVoiceCell = null
        }
        if (requestCode == 10 && resultCode == RESULT_OK) data?.data?.let { uri ->
            contentResolver.openOutputStream(uri)?.use {
                it.write(("\uFEFF" + pendingCsv).toByteArray(Charsets.UTF_8))
            }
            Toast.makeText(this, if (isEnglish) "File saved" else "فایل ذخیره شد", Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveFullTableToGallery() {
        // Include all rows and columns, ignoring the current search and horizontal scroll.
        val previousQuery = searchQuery
        searchQuery = ""
        renderTable()
        table.post {
            try {
                val body = table.getChildAt(0) as LinearLayout
                val dataScroll = body.getChildAt(1) as HorizontalScrollView
                val dataContent = dataScroll.getChildAt(0)
                val leftRail = body.getChildAt(0)
                val rightRail = body.getChildAt(2)
                val fullWidth = (leftRail.width + dataContent.measuredWidth + rightRail.width).coerceAtLeast(1)
                val bodyHeight = body.height.coerceAtLeast(1)
                val bitmap = Bitmap.createBitmap(fullWidth, bodyHeight + grandTotalView.height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                canvas.drawColor(prefs.getInt("table_color", themePalette()[4]))
                leftRail.draw(canvas)
                canvas.save()
                canvas.translate(leftRail.width.toFloat(), 0f)
                dataContent.draw(canvas)
                canvas.restore()
                canvas.save()
                canvas.translate((leftRail.width + dataContent.measuredWidth).toFloat(), 0f)
                rightRail.draw(canvas)
                canvas.restore()
                canvas.save()
                canvas.translate(0f, bodyHeight.toFloat())
                grandTotalView.draw(canvas)
                canvas.restore()
                val uri = MediaStore.Images.Media.insertImage(
                    contentResolver, bitmap, "آمار - $activePage", "تصویر کامل جدول صفحه $activePage"
                )
                bitmap.recycle()
                if (uri == null) throw IllegalStateException("Gallery save failed")
                Toast.makeText(this, if (isEnglish) "Full table saved to Gallery" else "تصویر کامل جدول در گالری ذخیره شد", Toast.LENGTH_LONG).show()
            } catch (_: Exception) {
                Toast.makeText(this, if (isEnglish) "Could not save the full table image" else "ذخیره تصویر کامل جدول انجام نشد", Toast.LENGTH_LONG).show()
            } finally {
                searchQuery = previousQuery
                renderTable()
            }
        }
    }

    private fun exportImage() {
        // Share the complete table, not just the portion currently visible on screen.
        val previousQuery = searchQuery
        searchQuery = ""
        renderTable()
        table.post {
            var bitmap: Bitmap? = null
            try {
                val body = table.getChildAt(0) as LinearLayout
                val dataScroll = body.getChildAt(1) as HorizontalScrollView
                val dataContent = dataScroll.getChildAt(0)
                val leftRail = body.getChildAt(0)
                val rightRail = body.getChildAt(2)
                val fullWidth = (leftRail.width + dataContent.measuredWidth + rightRail.width).coerceAtLeast(1)
                val bodyHeight = body.height.coerceAtLeast(1)
                bitmap = Bitmap.createBitmap(fullWidth, bodyHeight + grandTotalView.height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap!!)
                canvas.drawColor(prefs.getInt("table_color", Color.rgb(242, 233, 225)))
                leftRail.draw(canvas)
                canvas.save()
                canvas.translate(leftRail.width.toFloat(), 0f)
                dataContent.draw(canvas)
                canvas.restore()
                canvas.save()
                canvas.translate((leftRail.width + dataContent.measuredWidth).toFloat(), 0f)
                rightRail.draw(canvas)
                canvas.restore()
                canvas.save()
                canvas.translate(0f, bodyHeight.toFloat())
                grandTotalView.draw(canvas)
                canvas.restore()

                val uri = MediaStore.Images.Media.insertImage(
                    contentResolver, bitmap, "آمار - $activePage", "تصویر کامل جدول صفحه $activePage"
                ) ?: throw IllegalStateException("Image export failed")
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, android.net.Uri.parse(uri))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(share, if (isEnglish) "Share full table" else "اشتراک کامل جدول"))
            } catch (_: Exception) {
                Toast.makeText(this, if (isEnglish) "Could not share the full table" else "اشتراک کامل جدول انجام نشد", Toast.LENGTH_LONG).show()
            } finally {
                bitmap?.recycle()
                searchQuery = previousQuery
                renderTable()
            }
        }
    }
}
