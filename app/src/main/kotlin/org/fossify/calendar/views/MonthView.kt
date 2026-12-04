package org.fossify.calendar.views

import android.content.Context
import android.graphics.*
import android.text.TextPaint
import android.util.AttributeSet
import android.util.SparseIntArray
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import org.fossify.calendar.R
import org.fossify.calendar.extensions.*
import org.fossify.calendar.helpers.COLUMN_COUNT
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.ROW_COUNT
import org.fossify.calendar.models.DayMonthly
import org.fossify.calendar.models.Event
import org.fossify.calendar.models.MonthViewEvent
import org.fossify.commons.extensions.*
import org.fossify.commons.helpers.FontHelper
import org.fossify.commons.helpers.HIGHER_ALPHA
import org.fossify.commons.helpers.LOWER_ALPHA
import org.fossify.commons.helpers.MEDIUM_ALPHA
import org.joda.time.DateTime
import org.joda.time.DateTimeConstants
import org.joda.time.Days
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// used in the Monthly view fragment, 1 view per screen
class MonthView(context: Context, attrs: AttributeSet, defStyle: Int) : View(context, attrs, defStyle) {
    companion object {
        private const val EVENT_DOT_COLUMN_COUNT = 3
        private const val EVENT_DOT_ROW_COUNT = 1
        private const val WEEK_DIVIDER_ALPHA = 0.12f
        private const val TODAY_CELL_BG_ALPHA = 0.08f
        private const val WEEKDAY_HEADER_ALPHA = 0.6f
        private const val TINTED_EVENT_BG_ALPHA_LIGHT = 0.16f
        private const val TINTED_EVENT_BG_ALPHA_DARK = 0.24f
        private const val TINTED_EVENT_TEXT_MAX_LIGHTNESS = 0.45f
        private const val TINTED_EVENT_TEXT_MIN_LIGHTNESS = 0.72f
    }

    private var textPaint: Paint
    private var eventTitlePaint: TextPaint
    private var gridPaint: Paint
    private var weekDividerPaint: Paint
    private var todayCellBackgroundPaint: Paint
    private var circleStrokePaint: Paint
    private var plusTextPaint: Paint
    private var eventDotPaint: Paint
    private var config = context.config
    private var dayWidth = 0f
    private var dayHeight = 0f
    private var primaryColor = 0
    private var textColor = 0
    private var sundayTextColor = 0
    private var saturdayTextColor = 0
    private var isDarkBackground = false
    private var weekDaysLetterHeight = 0
    private var eventTitleHeight = 0
    private var eventBarHeight = 0f
    private var eventCornerRadius = 0f
    private var eventVerticalPadding = 0f
    private var eventHorizontalPadding = 0f
    private var eventVerticalGap = 0f
    private var eventHorizontalMargin = 0f
    private var dayToEventMargin = 0f
    private var currDayOfWeek = 0
    private var smallPadding = 0
    private var maxEventsPerDay = 0
    private var horizontalOffset = 0
    private var showWeekNumbers = false
    private var dimPastEvents = true
    private var dimCompletedTasks = true
    private var isPrintVersion = false
    private var isMonthDayView = false
    private var allEvents = ArrayList<MonthViewEvent>()
    private var bgRectF = RectF()
    private var dayTextRect = Rect()
    private var dayLetters = ArrayList<String>()
    private var days = ArrayList<DayMonthly>()
    private var dayVerticalOffsets = SparseIntArray()
    private var selectedDayCoords = Point(-1, -1)

    constructor(context: Context, attrs: AttributeSet) : this(context, attrs, 0)

    init {
        primaryColor = context.getProperPrimaryColor()
        textColor = context.getProperTextColor()
        isDarkBackground = context.getProperBackgroundColor().getContrastColor() == Color.WHITE
        updateWeekendColors()
        showWeekNumbers = config.showWeekNumbers
        dimPastEvents = config.dimPastEvents
        dimCompletedTasks = config.dimCompletedTasks

        smallPadding = resources.displayMetrics.density.toInt()
        eventCornerRadius = resources.getDimension(R.dimen.month_view_event_corner_radius)
        eventVerticalPadding = resources.getDimension(R.dimen.month_view_event_vertical_padding)
        eventHorizontalPadding = resources.getDimension(R.dimen.month_view_event_horizontal_padding)
        eventVerticalGap = resources.getDimension(R.dimen.month_view_event_vertical_gap)
        eventHorizontalMargin = resources.getDimension(R.dimen.month_view_event_horizontal_margin)
        dayToEventMargin = resources.getDimension(R.dimen.month_view_day_to_event_margin)

        val normalTextSize = resources.getDimensionPixelSize(org.fossify.commons.R.dimen.normal_text_size)
        weekDaysLetterHeight = normalTextSize * 2

        val baseTypeface = FontHelper.getTypeface(context)
        textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = normalTextSize.toFloat()
            textAlign = Paint.Align.CENTER
            typeface = baseTypeface
        }

        eventDotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        plusTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            alpha = 175
            textSize = normalTextSize.toFloat()
            textAlign = Paint.Align.CENTER
            typeface = baseTypeface
        }

        gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor.adjustAlpha(LOWER_ALPHA)
        }

        weekDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor.adjustAlpha(WEEK_DIVIDER_ALPHA)
            strokeWidth = resources.getDimension(R.dimen.month_view_week_divider_height)
        }

        todayCellBackgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor.adjustAlpha(TODAY_CELL_BG_ALPHA)
            style = Paint.Style.FILL
        }

        circleStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = resources.getDimension(R.dimen.circle_stroke_width)
            color = primaryColor
        }

        val smallerTextSize = resources.getDimensionPixelSize(org.fossify.commons.R.dimen.smaller_text_size)
        eventTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = smallerTextSize.toFloat()
            textAlign = Paint.Align.LEFT
            typeface = Typeface.create(baseTypeface, Typeface.BOLD)
        }
        val fontMetrics = eventTitlePaint.fontMetrics
        eventTitleHeight = ceil((fontMetrics.descent - fontMetrics.ascent).toDouble()).toInt()
        eventBarHeight = eventTitleHeight + eventVerticalPadding * 2f

        initWeekDayLetters()
        setupCurrentDayOfWeekIndex()
    }

    private fun updateWeekendColors() {
        val useDarkPalette = isDarkBackground && !isPrintVersion
        sundayTextColor = ContextCompat.getColor(
            context,
            if (useDarkPalette) R.color.month_view_sunday_dark else R.color.month_view_sunday_light
        )
        saturdayTextColor = ContextCompat.getColor(
            context,
            if (useDarkPalette) R.color.month_view_saturday_dark else R.color.month_view_saturday_light
        )
    }

    fun updateDays(newDays: ArrayList<DayMonthly>, isMonthDayView: Boolean) {
        this.isMonthDayView = isMonthDayView
        days = newDays
        showWeekNumbers = config.showWeekNumbers
        horizontalOffset = context.getWeekNumberWidth()
        initWeekDayLetters()
        setupCurrentDayOfWeekIndex()
        groupAllEvents()
        invalidate()
    }

    private fun groupAllEvents() {
        allEvents.clear()
        days.forEach { day ->
            val dayIndexOnMonthView = day.indexOnMonthView

            day.dayEvents.forEach { event ->
                // make sure we properly handle events lasting multiple days and repeating ones
                val validDayEvent = isDayValid(event, day.code)
                val lastEvent = allEvents.lastOrNull { it.id == event.id }
                val notYetAddedOrIsRepeatingEvent = lastEvent == null || lastEvent.endTS <= event.startTS

                // handle overlapping repeating events e.g. an event that lasts 3 days, but repeats every 2 days has a one day overlap
                val canOverlap = event.endTS - event.startTS > event.repeatInterval
                val shouldAddEvent = notYetAddedOrIsRepeatingEvent || canOverlap && (lastEvent.startTS < event.startTS)

                if (shouldAddEvent && !validDayEvent) {
                    val daysCnt = getEventLastingDaysCount(event)

                    val monthViewEvent = MonthViewEvent(
                        id = event.id!!,
                        title = event.title,
                        startTS = event.startTS,
                        endTS = event.endTS,
                        color = event.color,
                        startDayIndex = dayIndexOnMonthView,
                        daysCnt = daysCnt,
                        originalStartDayIndex = dayIndexOnMonthView,
                        isAllDay = event.getIsAllDay(),
                        isPastEvent = event.isPastEvent,
                        isTask = event.isTask(),
                        isTaskCompleted = event.isTaskCompleted(),
                        isAttendeeInviteDeclined = event.isAttendeeInviteDeclined(),
                        isEventCanceled = event.isEventCanceled()
                    )
                    allEvents.add(monthViewEvent)
                }
            }
        }

        allEvents = allEvents.asSequence().sortedWith(
            compareBy({ -it.daysCnt }, { !it.isAllDay }, { it.startTS }, { it.endTS }, { it.startDayIndex }, { it.title })
        ).toMutableList() as ArrayList<MonthViewEvent>
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        dayVerticalOffsets.clear()
        measureDaySize(canvas)

        if (!isMonthDayView && !isPrintVersion) {
            drawTodayCellBackground(canvas)
        }

        if (!isMonthDayView) {
            drawWeekDividers(canvas)
        }

        if (config.showGrid && !isMonthDayView) {
            drawGrid(canvas)
        }

        addWeekDayLetters(canvas)
        if (showWeekNumbers && days.isNotEmpty()) {
            addWeekNumbers(canvas)
        }

        var curId = 0
        for (y in 0 until ROW_COUNT) {
            for (x in 0 until COLUMN_COUNT) {
                val day = days.getOrNull(curId)
                if (day != null) {
                    val dayNumber = day.value.toString()
                    val dayTextPaint = getTextPaint(day)
                    dayTextPaint.getTextBounds(dayNumber, 0, dayNumber.length, dayTextRect)
                    val xPos = x * dayWidth + horizontalOffset
                    val yPos = y * dayHeight + weekDaysLetterHeight
                    val textY = if (isMonthDayView) {
                        yPos + dayTextPaint.textSize
                    } else {
                        yPos + dayTextPaint.textSize * 1.25f
                    }
                    val xPosCenter = xPos + dayWidth / 2f
                    val circleCenterY = textY - dayTextRect.height() / 2f
                    val circleRadius = dayTextPaint.textSize * 0.8f

                    val isDaySelected = selectedDayCoords.x != -1 && x == selectedDayCoords.x && y == selectedDayCoords.y
                    if (isDaySelected) {
                        canvas.drawCircle(
                            xPosCenter,
                            circleCenterY,
                            circleRadius,
                            circleStrokePaint
                        )
                        if (day.isToday) {
                            dayTextPaint.color = textColor
                        }
                    } else if (day.isToday && !isPrintVersion) {
                        canvas.drawCircle(
                            xPosCenter,
                            circleCenterY,
                            circleRadius,
                            getCirclePaint(day)
                        )
                    }

                    // mark days with a dot for each event
                    if (isMonthDayView && !isDaySelected && !day.isToday && day.dayEvents.isNotEmpty()) {
                        val height = dayTextRect.height() * 1.25f
                        val eventCount = day.dayEvents.size
                        val dotRadius = dayTextPaint.textSize * 0.2f
                        val stepSize = dotRadius * 2.5f
                        val columnCount = EVENT_DOT_COLUMN_COUNT

                        val dayEventsSorted = day.dayEvents
                            .asSequence()
                            .sortedWith(
                                comparator = compareBy({ it.startTS }, { it.endTS }, { it.title })
                            )
                            .distinctBy { it.color }

                        var xDot: Float
                        var yDot = yPos + height + dayTextPaint.textSize / 2
                        var indexInRow: Int

                        val dotCount = dayEventsSorted.count()
                        for ((index, event) in dayEventsSorted.withIndex()) {
                            indexInRow = index % columnCount
                            xDot = xPosCenter + stepSize * (indexInRow - (min(dotCount, columnCount)) / 2)
                            if (dotCount % 2 == 0) { // center even number of dots
                                xDot += stepSize / 2
                            }

                            if (index > 0 && indexInRow == 0) { // next row of dots
                                yDot += stepSize
                            }

                            // Always show a + sign if the event count exceeds columnCount.
                            if (eventCount - 1 != index && index >= columnCount * EVENT_DOT_ROW_COUNT - 1) {
                                plusTextPaint.textSize = stepSize * 1.5f
                                canvas.drawText("+", xDot, yDot + dotRadius * 1.2f, plusTextPaint)
                                break
                            } else {
                                val paint = eventDotPaint.apply { color = event.color }
                                canvas.drawCircle(xDot, yDot, dotRadius, paint)
                            }
                        }
                    }

                    canvas.drawText(dayNumber, xPosCenter, textY, dayTextPaint)
                    val firstEventTopOffset = (weekDaysLetterHeight + (circleCenterY - yPos) + circleRadius + dayToEventMargin).roundToInt()
                    dayVerticalOffsets.put(day.indexOnMonthView, firstEventTopOffset)
                }
                curId++
            }
        }

        if (!isMonthDayView) {
            for (event in allEvents) {
                drawEvent(event, canvas)
            }
        }
    }

    private fun drawTodayCellBackground(canvas: Canvas) {
        val today = days.firstOrNull { it.isToday } ?: return
        val x = today.indexOnMonthView % COLUMN_COUNT
        val y = today.indexOnMonthView / COLUMN_COUNT
        val left = x * dayWidth + horizontalOffset
        val top = y * dayHeight + weekDaysLetterHeight
        canvas.drawRect(left, top, left + dayWidth, top + dayHeight, todayCellBackgroundPaint)
    }

    private fun drawWeekDividers(canvas: Canvas) {
        for (i in 0 until ROW_COUNT) {
            val lineY = i * dayHeight + weekDaysLetterHeight
            canvas.drawLine(0f, lineY, canvas.width.toFloat(), lineY, weekDividerPaint)
        }
    }

    private fun drawGrid(canvas: Canvas) {
        // vertical lines
        for (i in 0 until COLUMN_COUNT) {
            var lineX = i * dayWidth
            if (showWeekNumbers) {
                lineX += horizontalOffset
            }
            canvas.drawLine(lineX, 0f, lineX, canvas.height.toFloat(), gridPaint)
        }

        // top and bottom horizontal lines
        canvas.drawLine(0f, 0f, canvas.width.toFloat(), 0f, gridPaint)
        canvas.drawLine(0f, canvas.height.toFloat(), canvas.width.toFloat(), canvas.height.toFloat(), gridPaint)
    }

    private fun addWeekDayLetters(canvas: Canvas) {
        val headerPaint = getColoredPaint(textColor.adjustAlpha(WEEKDAY_HEADER_ALPHA))
        for (i in 0 until COLUMN_COUNT) {
            val xPos = horizontalOffset + (i + 1) * dayWidth - dayWidth / 2f
            canvas.drawText(dayLetters[i], xPos, weekDaysLetterHeight * 0.7f, headerPaint)
        }
    }

    private fun addWeekNumbers(canvas: Canvas) {
        val weekNumberPaint = Paint(textPaint)

        for (i in 0 until ROW_COUNT) {
            val weekDays = days.subList(i * 7, i * 7 + 7)
            weekNumberPaint.color = if (weekDays.any { it.isToday && !isPrintVersion }) primaryColor else textColor

            // fourth day of the week determines the week of the year number
            val weekOfYear = days.getOrNull(i * 7 + 3)?.weekOfYear ?: 1
            val id = "$weekOfYear:"
            val horizontalMarginFactor = 0.5f
            val xPos = horizontalOffset * horizontalMarginFactor
            val yPos = i * dayHeight + weekDaysLetterHeight
            canvas.drawText(id, xPos, yPos + textPaint.textSize * 1.25f, weekNumberPaint)
        }
    }

    private fun measureDaySize(canvas: Canvas) {
        dayWidth = (canvas.width - horizontalOffset) / 7f
        dayHeight = (canvas.height - weekDaysLetterHeight) / ROW_COUNT.toFloat()
        val availableHeightForEvents = (dayHeight - textPaint.textSize * 1.8f - dayToEventMargin).coerceAtLeast(0f)
        val slotHeight = eventBarHeight + eventVerticalGap
        maxEventsPerDay = if (slotHeight > 0f) (availableHeightForEvents / slotHeight).toInt() else 0
    }

    private fun drawEvent(event: MonthViewEvent, canvas: Canvas) {
        var verticalOffset = 0
        val spanInRow = min(event.daysCnt, COLUMN_COUNT - event.startDayIndex % COLUMN_COUNT)
        for (i in 0 until spanInRow) {
            verticalOffset = max(verticalOffset, dayVerticalOffsets[event.startDayIndex + i])
        }
        val xPos = event.startDayIndex % COLUMN_COUNT * dayWidth + horizontalOffset
        val yPos = (event.startDayIndex / COLUMN_COUNT) * dayHeight
        val xPosCenter = xPos + dayWidth / 2f
        val cellBottomOffset = weekDaysLetterHeight + dayHeight

        if (verticalOffset + eventBarHeight > cellBottomOffset) {
            val paint = getTextPaint(days[event.startDayIndex])
            paint.color = textColor
            val overflowY = min(yPos + verticalOffset + eventTitleHeight * 0.8f, yPos + cellBottomOffset - smallPadding * 2f)
            canvas.drawText("...", xPosCenter, overflowY, paint)
            return
        }

        // event background rectangle
        val bgLeft = xPos + eventHorizontalMargin
        val bgTop = yPos + verticalOffset
        var bgRight = xPos + dayWidth * event.daysCnt - eventHorizontalMargin
        val bgBottom = bgTop + eventBarHeight
        if (bgRight > canvas.width.toFloat()) {
            bgRight = canvas.width.toFloat() - eventHorizontalMargin
            val newStartDayIndex = (event.startDayIndex / COLUMN_COUNT + 1) * COLUMN_COUNT
            if (newStartDayIndex < 42) {
                val newEvent = event.copy(
                    startDayIndex = newStartDayIndex,
                    daysCnt = event.daysCnt - (newStartDayIndex - event.startDayIndex)
                )
                drawEvent(newEvent, canvas)
            }
        }

        bgRectF.set(bgLeft, bgTop, bgRight, bgBottom)
        canvas.drawRoundRect(bgRectF, eventCornerRadius, eventCornerRadius, getEventBackgroundColor(event))

        val specificEventTitlePaint = getEventTitlePaint(event)
        val contentLeft = bgLeft + eventHorizontalPadding
        val contentRight = bgRight - eventHorizontalPadding
        val availableWidth = (contentRight - contentLeft).coerceAtLeast(0f)

        val iconSize = (eventTitleHeight * 0.85f).roundToInt()
        val iconGap = smallPadding * 2f
        val taskIconBlockWidth = if (event.isTask) iconSize + iconGap else 0f
        val titleWidth = specificEventTitlePaint.measureText(event.title)
        val totalContentWidth = taskIconBlockWidth + titleWidth

        val fontMetrics = specificEventTitlePaint.fontMetrics
        val bgCenterY = (bgTop + bgBottom) / 2f
        val textBaselineY = bgCenterY - (fontMetrics.ascent + fontMetrics.descent) / 2f

        val fitsInBar = totalContentWidth <= availableWidth
        val contentStartX = if (fitsInBar) {
            contentLeft + (availableWidth - totalContentWidth) / 2f
        } else {
            contentLeft
        }

        if (!fitsInBar) {
            canvas.save()
            canvas.clipRect(contentLeft, bgTop, contentRight, bgBottom)
        }

        if (event.isTask) {
            val taskIcon = resources.getColoredDrawableWithColor(R.drawable.ic_task_vector, specificEventTitlePaint.color).mutate()
            val iconLeft = contentStartX.roundToInt()
            val iconTop = (bgCenterY - iconSize / 2f).roundToInt()
            taskIcon.setBounds(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize)
            taskIcon.draw(canvas)
        }

        canvas.drawText(event.title, contentStartX + taskIconBlockWidth, textBaselineY, specificEventTitlePaint)

        if (!fitsInBar) {
            canvas.restore()
        }

        val nextOffset = (verticalOffset + eventBarHeight + eventVerticalGap).roundToInt()
        for (i in 0 until spanInRow) {
            dayVerticalOffsets.put(event.startDayIndex + i, nextOffset)
        }
    }

    private fun isTintedEvent(event: MonthViewEvent): Boolean {
        return !event.isAllDay && event.daysCnt <= 1
    }

    private fun getTintedEventTextColor(eventColor: Int): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(eventColor, hsl)
        val useDarkPalette = isDarkBackground && !isPrintVersion
        if (useDarkPalette) {
            hsl[2] = max(hsl[2], TINTED_EVENT_TEXT_MIN_LIGHTNESS)
        } else {
            hsl[2] = min(hsl[2], TINTED_EVENT_TEXT_MAX_LIGHTNESS)
        }
        return ColorUtils.HSLToColor(hsl)
    }

    private fun getTextPaint(startDay: DayMonthly): Paint {
        var paintColor = when {
            !isPrintVersion && startDay.isToday -> primaryColor.getContrastColor()
            else -> when (context.getDayOfWeekForIndex(startDay.indexOnMonthView % COLUMN_COUNT)) {
                DateTimeConstants.SUNDAY -> sundayTextColor
                DateTimeConstants.SATURDAY -> saturdayTextColor
                else -> textColor
            }
        }

        if (!startDay.isThisMonth) {
            paintColor = paintColor.adjustAlpha(MEDIUM_ALPHA)
        }

        return getColoredPaint(paintColor)
    }

    private fun getColoredPaint(color: Int): Paint {
        val curPaint = Paint(textPaint)
        curPaint.color = color
        return curPaint
    }

    private fun getEventBackgroundColor(event: MonthViewEvent): Paint {
        val adjustAlpha = when {
            event.isTask -> dimCompletedTasks && event.isTaskCompleted
            else -> dimPastEvents && event.isPastEvent && !isPrintVersion
        }

        val paintColor = if (isTintedEvent(event)) {
            val useDarkPalette = isDarkBackground && !isPrintVersion
            val baseAlpha = if (useDarkPalette) TINTED_EVENT_BG_ALPHA_DARK else TINTED_EVENT_BG_ALPHA_LIGHT
            val finalAlpha = if (adjustAlpha) baseAlpha * 0.6f else baseAlpha
            event.color.adjustAlpha(finalAlpha)
        } else {
            if (adjustAlpha) event.color.adjustAlpha(MEDIUM_ALPHA) else event.color
        }

        return getColoredPaint(paintColor)
    }

    private fun getEventTitlePaint(event: MonthViewEvent): TextPaint {
        var paintColor = if (isTintedEvent(event)) {
            getTintedEventTextColor(event.color)
        } else {
            event.color.getContrastColor()
        }

        val adjustAlpha = when {
            event.isTask -> dimCompletedTasks && event.isTaskCompleted
            else -> dimPastEvents && event.isPastEvent && !isPrintVersion
        }

        if (adjustAlpha) {
            paintColor = paintColor.adjustAlpha(HIGHER_ALPHA)
        }

        val curPaint = TextPaint(eventTitlePaint)
        curPaint.color = paintColor
        curPaint.isStrikeThruText = event.shouldStrikeThrough()
        return curPaint
    }

    private fun getCirclePaint(day: DayMonthly): Paint {
        val curPaint = Paint(textPaint)
        var paintColor = primaryColor
        if (!day.isThisMonth) {
            paintColor = paintColor.adjustAlpha(MEDIUM_ALPHA)
        }
        curPaint.color = paintColor
        return curPaint
    }

    private fun initWeekDayLetters() {
        dayLetters = context.withFirstDayOfWeekToFront(
            context.resources.getStringArray(org.fossify.commons.R.array.week_days_short).toList()
        )
    }

    private fun setupCurrentDayOfWeekIndex() {
        if (days.firstOrNull { it.isToday && it.isThisMonth } == null) {
            currDayOfWeek = -1
            return
        }

        currDayOfWeek = context.getProperDayIndexInWeek(DateTime())
    }

    // take into account cases when an event starts on the previous screen, subtract those days
    private fun getEventLastingDaysCount(event: Event): Int {
        val startDateTime = Formatter.getDateTimeFromTS(event.startTS)
        val endDateTime = Formatter.getDateTimeFromTS(event.endTS)
        val code = days.first().code
        val screenStartDateTime = Formatter.getDateTimeFromCode(code).toLocalDate()
        var eventStartDateTime = Formatter.getDateTimeFromTS(startDateTime.seconds()).toLocalDate()
        val eventEndDateTime = Formatter.getDateTimeFromTS(endDateTime.seconds()).toLocalDate()
        val diff = Days.daysBetween(screenStartDateTime, eventStartDateTime).days
        if (diff < 0) {
            eventStartDateTime = screenStartDateTime
        }

        val isMidnight = Formatter.getDateTimeFromTS(endDateTime.seconds()) == Formatter.getDateTimeFromTS(endDateTime.seconds()).withTimeAtStartOfDay()
        val numDays = Days.daysBetween(eventStartDateTime, eventEndDateTime).days
        val daysCnt = if (numDays == 1 && isMidnight) 0 else numDays
        return daysCnt + 1
    }

    private fun isDayValid(event: Event, code: String): Boolean {
        val date = Formatter.getDateTimeFromCode(code)
        return event.startTS != event.endTS && Formatter.getDateTimeFromTS(event.endTS) == Formatter.getDateTimeFromTS(date.seconds()).withTimeAtStartOfDay()
    }

    fun togglePrintMode() {
        isPrintVersion = !isPrintVersion
        textColor = if (isPrintVersion) {
            resources.getColor(org.fossify.commons.R.color.theme_light_text_color, null)
        } else {
            context.getProperTextColor()
        }

        updateWeekendColors()
        textPaint.color = textColor
        gridPaint.color = textColor.adjustAlpha(LOWER_ALPHA)
        weekDividerPaint.color = textColor.adjustAlpha(WEEK_DIVIDER_ALPHA)
        todayCellBackgroundPaint.color = textColor.adjustAlpha(TODAY_CELL_BG_ALPHA)
        invalidate()
        initWeekDayLetters()
    }

    fun updateCurrentlySelectedDay(x: Int, y: Int) {
        selectedDayCoords = Point(x, y)
        invalidate()
    }
}
