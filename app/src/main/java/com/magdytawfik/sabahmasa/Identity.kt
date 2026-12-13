package com.magdytawfik.sabahmasa

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

internal val paperLight = lightColorScheme(
    primary=Color(0xFF4E6B3A),onPrimary=Color(0xFFFFFFFF),primaryContainer=Color(0xFFDCE8CC),onPrimaryContainer=Color(0xFF1B2C10),
    secondary=Color(0xFF7D6E4E),onSecondary=Color.White,secondaryContainer=Color(0xFFEFE6D0),onSecondaryContainer=Color(0xFF342A17),
    tertiary=Color(0xFF9A6644),onTertiary=Color.White,tertiaryContainer=Color(0xFFF0DFD0),onTertiaryContainer=Color(0xFF3A2416),
    background=Color(0xFFFAF7EF),onBackground=Color(0xFF23261E),surface=Color(0xFFFFFDF7),
    surfaceContainerLowest=Color(0xFFFFFDF7),surfaceContainerLow=Color(0xFFF4F0E4),surfaceContainer=Color(0xFFEEE9DB),surfaceContainerHigh=Color(0xFFE7E1D1),surfaceContainerHighest=Color(0xFFE7E1D1),
    onSurface=Color(0xFF23261E),onSurfaceVariant=Color(0xFF55594B),surfaceVariant=Color(0xFFF4F0E4),
    outline=Color(0xFFC9C2AE),outlineVariant=Color(0xFFE3DDCC),error=Color(0xFFA8322A)
)
internal val paperDark = darkColorScheme(
    primary=Color(0xFFB5CF9C),onPrimary=Color(0xFF202C17),primaryContainer=Color(0xFF343E29),onPrimaryContainer=Color(0xFFE8E4D6),
    secondary=Color(0xFFD0C5A4),onSecondary=Color(0xFF262A1F),secondaryContainer=Color(0xFF343628),onSecondaryContainer=Color(0xFFE8E4D6),
    tertiary=Color(0xFFD2A990),onTertiary=Color(0xFF2C1F16),tertiaryContainer=Color(0xFF392D23),onTertiaryContainer=Color(0xFFE8E4D6),
    background=Color(0xFF14160F),onBackground=Color(0xFFE8E4D6),surface=Color(0xFF1C1F16),surfaceVariant=Color(0xFF262A1F),
    surfaceContainerLowest=Color(0xFF14160F),surfaceContainerLow=Color(0xFF1C1F16),surfaceContainer=Color(0xFF262A1F),surfaceContainerHigh=Color(0xFF2E3126),surfaceContainerHighest=Color(0xFF34372C),
    onSurface=Color(0xFFE8E4D6),onSurfaceVariant=Color(0xFFB9B6A6),outline=Color(0xFF969684),outlineVariant=Color(0xFF363A2F)
)
internal val amiriBold = FontFamily(Font(R.font.amiri_bold, FontWeight.Bold))

@Composable internal fun OliveProgress(done:Int,total:Int, modifier:Modifier=Modifier) {
    val cs=MaterialTheme.colorScheme
    val tall=floatArrayOf(-8f,9f,-12f,7f,-10f,11f,-7f)
    val long=floatArrayOf(8f,12f,11f,9f,13f,11f,8f)
    val fraction=if(total<=0) 0f else (done.toFloat()/total).coerceIn(0f,1f)
    Canvas(modifier.height(30.dp).semantics { contentDescription="تقدّم ورد اليوم: ${ar(done)} من ${ar(total)}" }) {
        val m=5.dp.toPx(); val span=(size.width-2*m).coerceAtLeast(0f)
        fun stem(t:Float)=Offset(size.width-m-t*span, size.height*(.57f-.09f*t+ .11f*t*t))
        val steps=36
        val path=androidx.compose.ui.graphics.Path().apply {
            val start=stem(0f); moveTo(start.x,start.y)
            for(i in 1..steps) stem(i.toFloat()/steps).let{lineTo(it.x,it.y)}
        }
        drawPath(path,cs.outline.copy(alpha=.90f),style=Stroke(1.dp.toPx(),cap=StrokeCap.Round))
        if(fraction>0f) {
            val fill=androidx.compose.ui.graphics.Path().apply {
                val start=stem(0f); moveTo(start.x,start.y)
                for(i in 1..steps) stem(fraction*i/steps).let{lineTo(it.x,it.y)}
            }
            drawPath(fill,cs.primary,style=Stroke(1.6.dp.toPx(),cap=StrokeCap.Round))
        }
        tall.indices.forEach { j ->
            val t=(j+.63f)/tall.size
            val (x,y)=stem(t)
            val h=tall[j].dp.toPx(); val w=long[j].dp.toPx()
            val leaf=androidx.compose.ui.graphics.Path().apply {
                moveTo(x,y); quadraticTo(x-w*.08f,y+h*.88f,x-w,y+h)
                quadraticTo(x-w*.87f,y+h*.18f,x,y); close()
            }
            if(t<=fraction) drawPath(leaf,cs.primary) else drawPath(leaf,cs.outline.copy(alpha=.87f),style=Stroke(1.dp.toPx()))
        }
    }
}

@Composable internal fun OilCounter(item:Item, tap:()->Unit, compact:Boolean=false) {
    val cs=MaterialTheme.colorScheme
    val progress=remember { Animatable(1f) }
    var pulses by remember { mutableIntStateOf(0) }
    LaunchedEffect(pulses) { if(pulses>0) { progress.snapTo(0f); progress.animateTo(1f,tween(300,easing=LinearOutSlowInEasing)) } }
    val number=item.remaining
    val action={ pulses++; tap() }
    Box(Modifier.fillMaxWidth().height(if(compact) 76.dp else 88.dp).clip(CircleShape)
        .clickable(onClickLabel="العدّ",role=Role.Button,onClick=action)
        .semantics { liveRegion=LiveRegionMode.Polite; stateDescription="المتبقي ${ar(number)}" }.testTag("count-${item.dhikr.id}"),
        contentAlignment=Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val rad=(if(compact) 35.dp else 39.dp).toPx()
            drawCircle(cs.primaryContainer,rad)
            drawCircle(cs.primary,rad,style=Stroke(1.75.dp.toPx()))
            if(progress.value < 1f) drawCircle(cs.primary.copy(alpha=(1f-progress.value)*.20f),rad*(.36f+progress.value*.74f))
        }
        Text(ar(number),fontFamily=amiriBold,fontWeight=FontWeight.Bold,fontSize=62.sp,lineHeight=70.sp,color=cs.onPrimaryContainer)
    }
}

@Composable internal fun CycleStillness(done: Boolean, content:@Composable ()->Unit) {
    var show by remember { mutableStateOf(false) }
    val arc=remember { Animatable(0f) }
    val fade=remember { Animatable(1f) }
    LaunchedEffect(done) {
        if(done) {
            arc.animateTo(360f,tween(300,easing=LinearOutSlowInEasing))
            fade.animateTo(0f,tween(300)); kotlinx.coroutines.delay(1000); show=true
        } else { show=false; arc.snapTo(0f); fade.snapTo(1f) }
    }
    val ink=MaterialTheme.colorScheme.primary
    if(show) content() else Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
        Canvas(Modifier.size(70.dp)) { drawArc(ink.copy(alpha=fade.value*.72f),-90f,arc.value,false,style=Stroke(1.dp.toPx(),cap=StrokeCap.Round)) }
    }
}

@Composable internal fun HistoryCalendar(done:Map<java.time.LocalDate,Float>, back:()->Unit) {
    val cs=MaterialTheme.colorScheme
    val locale=java.util.Locale.forLanguageTag("ar-EG")
    val monthFormat=java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy",locale).withDecimalStyle(java.time.format.DecimalStyle.of(locale))
    val today=java.time.LocalDate.now()
    var monthShift by remember { mutableIntStateOf(0) }
    val month=java.time.YearMonth.from(today).plusMonths(monthShift.toLong())
    val offset=(month.atDay(1).dayOfWeek.value+1)%7
    val weekdays=listOf("س","ح","ن","ث","ر","خ","ج")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(13.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            TextButton(back,Modifier.testTag("history-back")){Text("رجوع")}
            Text("أثر الأيام",Modifier.weight(1f),style=MaterialTheme.typography.headlineMedium)
        }
        Text("ما قرأته في كل يوم",style=MaterialTheme.typography.bodyLarge,color=cs.onSurfaceVariant)
        Column(Modifier.fillMaxWidth().testTag("history-calendar")) {
            HorizontalDivider(color=cs.outlineVariant)
            Column(Modifier.padding(vertical=10.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                    TextButton({monthShift--},Modifier.testTag("history-previous")){Text("‹",fontSize=24.sp)}
                    Text(month.atDay(1).format(monthFormat),style=MaterialTheme.typography.titleLarge)
                    TextButton({monthShift++},Modifier.testTag("history-next"),enabled=monthShift<0){Text("›",fontSize=24.sp)}
                }
                Row(Modifier.fillMaxWidth()) { weekdays.forEach{ Box(Modifier.weight(1f),contentAlignment=Alignment.Center){Text(it,style=MaterialTheme.typography.bodySmall,color=cs.onSurfaceVariant)} } }
                for(w in 0 until ((offset+month.lengthOfMonth()+6)/7)) {
                    Row(Modifier.fillMaxWidth()) {
                        for(d in 0..6) {
                            val day=w*7+d-offset+1
                            val date=if(day in 1..month.lengthOfMonth()) month.atDay(day) else null
                            val recorded=date!=null && done.containsKey(date)
                            val current=date==today
                            val meaningful=if(date!=null) "${ar(day)} ${date.format(java.time.format.DateTimeFormatter.ofPattern("MMMM",locale))}" else null
                            Column(Modifier.weight(1f).heightIn(min=37.dp).then(if(meaningful==null) Modifier else Modifier.clearAndSetSemantics {
                                contentDescription=meaningful
                                if(current) stateDescription="اليوم"
                                if(recorded) stateDescription=if(current) "اليوم، فيه قراءة" else "فيه قراءة"
                            }),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                                if(date!=null) {
                                    val tint=if(recorded || current) cs.primary else cs.onSurfaceVariant
                                    Text(ar(day),color=if(date.isAfter(today)) cs.onSurfaceVariant.copy(alpha=.72f) else tint,
                                        style=MaterialTheme.typography.bodySmall,fontWeight=if(recorded||current) FontWeight.Bold else FontWeight.Normal)
                                    if(recorded) Canvas(Modifier.size(6.dp)){drawCircle(cs.primary)} else Spacer(Modifier.height(6.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
