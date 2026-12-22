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
import android.text.InputType
import java.text.DecimalFormat

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("amar_data", MODE_PRIVATE) }
    private val headers = mutableListOf("ردیف", "شرح", "تعداد", "مبلغ")
    private val rows = mutableListOf<MutableList<String>>()
    private lateinit var table: LinearLayout
    private lateinit var root: LinearLayout
    private var isEnglish = false
    private val fmt = DecimalFormat("#,##0.##")
    private var pendingCsv = ""
    private var selectedRow = 0
    private var selectedColumn = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isEnglish = prefs.getBoolean("english", false)
        load()

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 12, 12, 12)
            setBackgroundColor(Color.rgb(247, 248, 250))
        }

        val title = TextView(this).apply {
            textSize = 23f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(25, 48, 75))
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

        val actions = LinearLayout(this).apply { gravity = Gravity.CENTER }
        root.addView(actions)

        val scroll = HorizontalScrollView(this).apply {
            isFillViewport = true
            isHorizontalScrollBarEnabled = true
            layoutDirection = if (isEnglish) View.LAYOUT_DIRECTION_LTR else View.LAYOUT_DIRECTION_RTL
        }
        table = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = if (isEnglish) Gravity.START else Gravity.END
            layoutDirection = if (isEnglish) View.LAYOUT_DIRECTION_LTR else View.LAYOUT_DIRECTION_RTL
        }
        scroll.addView(table, android.widget.FrameLayout.LayoutParams(-1, -2, if (isEnglish) Gravity.LEFT else Gravity.RIGHT))
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val bottom = LinearLayout(this).apply { gravity = Gravity.CENTER }
        root.addView(bottom)

        setContentView(root)
        renderScreen()
    }

    private fun renderScreen() {
        val direction = if (isEnglish) View.LAYOUT_DIRECTION_LTR else View.LAYOUT_DIRECTION_RTL
        root.layoutDirection = direction
        root.getChildAt(0).let { titleView ->
            (titleView as TextView).text = prefs.getString("table_title", if (isEnglish) "▦  Property Control Statistics" else "▦  آمار کنترل اموال")
            titleView.setOnLongClickListener { editTextDialog(if (isEnglish) "Edit table title" else "ویرایش عنوان جدول", titleView.text.toString()) { value ->
                prefs.edit().putString("table_title", value).apply()
                titleView.text = value
            }; true }
        }

        val languageBar = root.getChildAt(1) as LinearLayout
        languageBar.removeAllViews()
        button(languageBar, if (isEnglish) "فارسی" else "English") {
            isEnglish = !isEnglish
            prefs.edit().putBoolean("english", isEnglish).apply()
            renderScreen()
        }

        val actions = root.getChildAt(2) as LinearLayout
        actions.removeAllViews()
        button(actions, if (isEnglish) "+ Row" else "＋ ردیف") { val at = (selectedRow + 1).coerceIn(0, rows.size); rows.add(at, MutableList(headers.size) { "" }.also { if (it.isNotEmpty()) it[0] = (at + 1).toString() }); renumberRows(); selectedRow = at; save(); renderTable() }
        button(actions, if (isEnglish) "+ Column" else "＋ ستون") { val at = (selectedColumn + 1).coerceIn(0, headers.size); headers.add(at, if (isEnglish) "Column ${headers.size + 1}" else "ستون ${headers.size + 1}"); rows.forEach { it.add(at, "") }; selectedColumn = at; save(); renderTable() }
        button(actions, if (isEnglish) "− Row" else "− ردیف") { if (rows.size > 1) rows.removeAt(selectedRow.coerceIn(0, rows.lastIndex)); renumberRows(); selectedRow = (selectedRow - 1).coerceAtLeast(0); save(); renderTable() }
        button(actions, if (isEnglish) "− Column" else "− ستون") {
            if (headers.size > 1) {
                headers.removeAt(selectedColumn.coerceIn(0, headers.lastIndex))
                rows.forEach { if (it.isNotEmpty()) it.removeAt(selectedColumn.coerceIn(0, it.lastIndex)) }
                selectedColumn = (selectedColumn - 1).coerceAtLeast(0)
                save()
                renderTable()
            }
        }

        val bottom = root.getChildAt(4) as LinearLayout
        bottom.removeAllViews()
        button(bottom, if (isEnglish) "Export Excel" else "خروجی اکسل") { exportCsv() }
        button(bottom, if (isEnglish) "Share Image" else "تصویر و اشتراک") { exportImage() }
        button(bottom, if (isEnglish) "Table Color" else "رنگ جدول") { chooseColor("table_color") { renderTable() } }
        renderTable()
    }

    private fun button(parent: LinearLayout, label: String, action: () -> Unit) {
        val key = "button_label_" + label
        parent.addView(Button(this).apply {
            text = prefs.getString(key, label)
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

    private fun cellParams(width: Int) = LinearLayout.LayoutParams(width, -2).apply { setMargins(1, 1, 1, 1) }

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
        setBackgroundColor(prefs.getInt("column_color_$index", Color.rgb(37, 64, 91)))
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
            else -> if (value.startsWith("ستون ")) "Column " + value.removePrefix("ستون ") else value
        }
    }

    private fun renderTable() {
        table.removeAllViews()
        table.setBackgroundColor(prefs.getInt("table_color", Color.rgb(242, 237, 228)))
        table.layoutDirection = View.LAYOUT_DIRECTION_LTR
        table.gravity = Gravity.RIGHT
        val railWidth = (92 * resources.displayMetrics.density).toInt()
        val dataDirection = if (isEnglish) View.LAYOUT_DIRECTION_LTR else View.LAYOUT_DIRECTION_RTL
        val availableDataWidth = (resources.displayMetrics.widthPixels - (24 * resources.displayMetrics.density).toInt() - railWidth).coerceAtLeast((100 * resources.displayMetrics.density).toInt())
        val cellWidth = maxOf((100 * resources.displayMetrics.density).toInt(), availableDataWidth / headers.size.coerceAtLeast(1))

        fun dataStrip(build: (LinearLayout) -> Unit): HorizontalScrollView {
            val strip = HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = true
                isFillViewport = false
                layoutDirection = View.LAYOUT_DIRECTION_LTR
                setBackgroundColor(prefs.getInt("table_color", Color.rgb(238, 190, 55)))
            }
            val content = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = dataDirection
            }
            content.minimumWidth = availableDataWidth
            build(content)
            strip.addView(content, android.widget.FrameLayout.LayoutParams(-2, -2))
            return strip
        }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            gravity = Gravity.RIGHT
        }
        top.addView(dataStrip { content ->
            headers.forEachIndexed { index, value -> content.addView(header(shownHeader(value), index), cellParams(cellWidth)) }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        val totalHeader = TextView(this).apply {
            text = prefs.getString("row_total_label", if (isEnglish) "Row Total" else "جمع ردیف")
            gravity = Gravity.CENTER
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setBackgroundColor(prefs.getInt("row_total_color", Color.rgb(37, 64, 91)))
            setPadding(6, 14, 6, 14)
            setOnLongClickListener {
                editTextDialog(if (isEnglish) "Edit row total heading" else "ویرایش عنوان جمع ردیف", text.toString()) { value ->
                    prefs.edit().putString("row_total_label", value).apply()
                    text = value
                }
                true
            }
            setOnClickListener { chooseColor("row_total_color") { renderTable() } }
        }
        top.addView(totalHeader, LinearLayout.LayoutParams(railWidth, -2))
        table.addView(top, LinearLayout.LayoutParams(-1, -2))

        rows.forEachIndexed { ri, row ->
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_LTR
                gravity = Gravity.RIGHT
                setBackgroundColor(prefs.getInt("row_color_$ri", Color.rgb(238, 190, 55)))
            }
            line.addView(dataStrip { content ->
                headers.forEachIndexed { ci, _ ->
                    val edit = EditText(this).apply {
                        setSingleLine(true)
                        isFocusable = true
                        isFocusableInTouchMode = true
                        isClickable = true
                        gravity = Gravity.CENTER
                        textSize = 14f
                        setText(row.getOrElse(ci) { "" })
                        setOnClickListener { selectedRow = ri; selectedColumn = ci }
                        setOnFocusChangeListener { _, focused -> if (focused) { selectedRow = ri; selectedColumn = ci } }
                        inputType = InputType.TYPE_CLASS_TEXT
                        setBackgroundColor(prefs.getInt("cell_color_${ri}_${ci}", prefs.getInt("column_color_$ci", if (ri % 2 == 0) Color.rgb(255, 250, 235) else Color.rgb(245, 238, 220))))
                        setPadding(5, 8, 5, 8)
                        setOnLongClickListener {
                            chooseColor("cell_color_${ri}_${ci}") { renderTable() }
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
                    content.addView(edit, cellParams(cellWidth))
                }
            }, LinearLayout.LayoutParams(0, -2, 1f))
            val sumCell = TextView(this).apply {
                tag = "sum$ri"
                gravity = Gravity.CENTER
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.rgb(20, 92, 70))
                setBackgroundColor(prefs.getInt("row_sum_color_$ri", Color.rgb(215, 235, 205)))
                setPadding(8, 14, 8, 14)
                setOnLongClickListener {
                    chooseColor("row_sum_color_$ri") { renderTable() }
                    true
                }
            }
            line.addView(sumCell, LinearLayout.LayoutParams(railWidth, -2))
            line.setOnLongClickListener {
                chooseColor("row_color_$ri") { renderTable() }
                true
            }
            table.addView(line, LinearLayout.LayoutParams(-1, -2))
        }
        table.addView(TextView(this).apply {
            tag = "grand"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            setTextColor(Color.rgb(25, 48, 75))
            setBackgroundColor(prefs.getInt("table_color", Color.rgb(242, 237, 228)))
            setPadding(12, 18, 12, 18)
        }, LinearLayout.LayoutParams(-1, -2))
        updateTotals()
    }

    private fun chooseColumnPosition() {
        val options = mutableListOf<String>()
        options.add(if (isEnglish) "At beginning" else "ابتدای ستون‌ها")
        headers.forEach { options.add((if (isEnglish) "After " else "بعد از ") + shownHeader(it)) }
        options.add(if (isEnglish) "At end" else "انتهای ستون‌ها")
        AlertDialog.Builder(this)
            .setTitle(if (isEnglish) "Insert column where?" else "ستون در کدام محل اضافه شود؟")
            .setItems(options.toTypedArray()) { _, selected ->
                val insertAt = selected.coerceIn(0, headers.size)
                headers.add(insertAt, if (isEnglish) "Column ${headers.size + 1}" else "ستون ${headers.size + 1}")
                rows.forEach { it.add(insertAt, "") }
                save()
                renderTable()
            }
            .setNegativeButton(if (isEnglish) "Cancel" else "انصراف", null)
            .show()
    }

    // Row totals are calculated horizontally from the numeric cells in that row.
    // No column totals are calculated or displayed.
    private fun updateTotals() {
        rows.forEachIndexed { ri, row ->
            (table.getChildAt(ri + 1) as? LinearLayout)?.let { line ->
                (line.getChildAt(1) as? TextView)?.text =
                    fmt.format(row.drop(1).sumOf { it.toDoubleOrNull() ?: 0.0 })
            }
        }
        val total = rows.sumOf { row -> row.drop(1).sumOf { it.toDoubleOrNull() ?: 0.0 } }
        (table.getChildAt(table.childCount - 1) as? TextView)?.text =
            (if (isEnglish) "Grand Total:  " else "جمع کل:  ") + fmt.format(total)
    }

    private fun renumberRows() {
        rows.forEachIndexed { index, row -> if (row.isNotEmpty()) row[0] = (index + 1).toString() }
    }

    private fun save() {
        prefs.edit()
            .putString("headers", headers.joinToString("\u001f"))
            .putString("rows", rows.joinToString("\u001e") { it.joinToString("\u001f") })
            .apply()
    }

    private fun load() {
        prefs.getString("headers", null)?.let { saved ->
            headers.clear()
            headers.addAll(saved.split("\u001f"))
        }
        prefs.getString("rows", null)?.let { saved ->
            rows.clear()
            saved.split("\u001e").filter { it.isNotEmpty() }
                .forEach { rows.add(it.split("\u001f").toMutableList()) }
        }
        if (rows.isEmpty()) repeat(5) { index ->
            rows.add(MutableList(headers.size) { "" }.also { it[0] = (index + 1).toString() })
        }
        // Migrate older saved tables by adding an editable serial-number column.
        if (headers.firstOrNull() != "ردیف") {
            headers.add(0, "ردیف")
            rows.forEachIndexed { index, row -> row.add(0, (index + 1).toString()) }
        }
        rows.forEachIndexed { index, row ->
            while (row.size < headers.size) row.add("")
            if (row.isNotEmpty() && row[0].isBlank()) row[0] = (index + 1).toString()
        }
    }

    private fun exportCsv() {
        val totalLabel = if (isEnglish) "Row Total" else "جمع ردیف"
        val grandLabel = if (isEnglish) "Grand Total" else "جمع کل"
        val outputRows = mutableListOf(headers.map { shownHeader(it) } + totalLabel)
        rows.forEach { row ->
            outputRows.add(row + fmt.format(row.drop(1).sumOf { it.toDoubleOrNull() ?: 0.0 }))
        }
        val total = rows.sumOf { row -> row.drop(1).sumOf { it.toDoubleOrNull() ?: 0.0 } }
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

    @Deprecated("Legacy document picker callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 10 && resultCode == RESULT_OK) data?.data?.let { uri ->
            contentResolver.openOutputStream(uri)?.use {
                it.write(("\uFEFF" + pendingCsv).toByteArray(Charsets.UTF_8))
            }
            Toast.makeText(this, if (isEnglish) "File saved" else "فایل ذخیره شد", Toast.LENGTH_SHORT).show()
        }
    }

    private fun exportImage() {
        val bitmap = Bitmap.createBitmap(table.width.coerceAtLeast(1), table.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        table.draw(Canvas(bitmap))
        val uri = MediaStore.Images.Media.insertImage(
            contentResolver, bitmap, "آمار کنترل اموال", "جدول آمار کنترل اموال"
        )
        if (uri != null) {
            val share = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, android.net.Uri.parse(uri))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(share, if (isEnglish) "Share table image" else "اشتراک تصویر جدول"))
        }
    }
}
