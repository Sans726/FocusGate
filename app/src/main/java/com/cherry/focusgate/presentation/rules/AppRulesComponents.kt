package com.cherry.focusgate.presentation.rules

import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cherry.focusgate.AppIconCache
import com.cherry.focusgate.LocalFocusGatePalette
import com.cherry.focusgate.core.data.AppRule
import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.presentation.main.PassIconV23
import com.cherry.focusgate.presentation.profile.profileAccentV61
import com.cherry.focusgate.presentation.profile.profileGlassV61
import com.cherry.focusgate.presentation.profile.profileSurfaceV61
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun RulesPerimeterHero(protected:Int,total:Int,pending:Int,locked:Boolean,reveal:Float) {
    val fg=LocalFocusGatePalette.current
    val scan=remember{Animatable(0f)}
    LaunchedEffect(Unit){delay(1200);while(true){scan.animateTo(1f,tween(1500,easing=FastOutSlowInEasing));scan.animateTo(0f,tween(900));delay(3600)}}
    Box(Modifier.fillMaxWidth().height(178.dp).graphicsLayer{alpha=reveal;translationY=(1f-reveal)*34f;scaleX=.94f+reveal*.06f;scaleY=.94f+reveal*.06f}
        .clip(RoundedCornerShape(38.dp)).background(profileSurfaceV61(fg,.76f)).border(1.dp,profileAccentV61(fg).copy(alpha=.27f),RoundedCornerShape(38.dp))) {
        Canvas(Modifier.matchParentSize()){
            val tone=profileAccentV61(fg);val radius=size.minDimension*.29f
            drawCircle(tone.copy(alpha=.05f+scan.value*.04f),radius*1.55f,Offset(size.width*.24f,size.height*.50f))
            repeat(3){i->drawArc(tone.copy(alpha=.16f+i*.07f),-90f+scan.value*30f+i*23f,210f-i*32f,false,Offset(size.width*.06f+i*7f,size.height*.18f+i*7f),androidx.compose.ui.geometry.Size(radius*1.55f-i*14f,radius*1.55f-i*14f),style=Stroke((1.2+i*.25).dp.toPx(),cap=StrokeCap.Round))}
            val y=size.height*(.14f+.72f*scan.value);drawLine(tone.copy(alpha=.08f+.20f*scan.value),Offset(size.width*.04f,y),Offset(size.width*.96f,y),2.dp.toPx(),StrokeCap.Round)
        }
        Row(Modifier.fillMaxSize().padding(20.dp),verticalAlignment=Alignment.CenterVertically){
            RulesPerimeterCore(protected,total,pending,Modifier.size(105.dp))
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)){
                Text(if(locked)"SELLO EN CURSO" else "MATRIZ EDITABLE",color=if(locked)fg.warning else profileAccentV61(fg),style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Black)
                Spacer(Modifier.height(4.dp))
                Text("$protected de $total",color=fg.text,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Black)
                Text("apps dentro del perímetro",color=fg.textMuted,style=MaterialTheme.typography.bodyMedium,fontWeight=FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text(if(pending==0)"Sello sincronizado" else "$pending cambios esperan tu sello",color=if(pending==0)fg.success else fg.warning,style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.Black)
            }
        }
    }
}

@Composable private fun RulesPerimeterCore(protected:Int,total:Int,pending:Int,modifier:Modifier){
    val fg=LocalFocusGatePalette.current;val life=rememberInfiniteTransition(label="rules-core")
    val pulse by life.animateFloat(0f,1f,infiniteRepeatable(tween(2100,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="rules-core-pulse")
    Canvas(modifier){val tone=profileAccentV61(fg);val sw=2.dp.toPx();drawCircle(tone.copy(alpha=.08f+pulse*.08f),size.minDimension*(.43f+pulse*.03f));drawCircle(tone,size.minDimension*.31f,style=Stroke(sw));repeat(6){i->val a=(-90f+i*60f)*Math.PI.toFloat()/180f;val p=Offset(center.x+kotlin.math.cos(a)*size.width*.31f,center.y+kotlin.math.sin(a)*size.height*.31f);drawLine(tone.copy(alpha=.20f),center,p,sw*.55f);drawCircle(if(i<((protected*6)/total.coerceAtLeast(1)))fg.success else tone.copy(alpha=.30f),3.5.dp.toPx(),p)};drawCircle(if(pending>0)fg.warning else fg.success,7.dp.toPx(),center)}
}

@Composable
internal fun RuleSearchInstrument(value:String,onValueChange:(String)->Unit){
    val fg=LocalFocusGatePalette.current;var focused by remember{mutableStateOf(false)}
    val glow by animateFloatAsState(if(focused)1f else 0f,tween(360),label="rule-search-focus")
    Row(Modifier.fillMaxWidth().height(62.dp).clip(RoundedCornerShape(23.dp)).background(profileGlassV61(fg,.62f))
        .border(1.dp,profileAccentV61(fg).copy(alpha=.20f+glow*.45f),RoundedCornerShape(23.dp)).padding(horizontal=14.dp),verticalAlignment=Alignment.CenterVertically){
        Canvas(Modifier.size(30.dp)){val tone=profileAccentV61(fg);val sw=1.8.dp.toPx();drawCircle(tone,size.width*(.22f+.04f*glow),Offset(size.width*.42f,size.height*.42f),style=Stroke(sw));drawLine(tone,Offset(size.width*.58f,size.height*.58f),Offset(size.width*(.82f+.06f*glow),size.height*(.82f+.06f*glow)),sw,StrokeCap.Round);if(focused)drawCircle(tone.copy(alpha=.28f),size.width*.39f,Offset(size.width*.42f,size.height*.42f),style=Stroke(sw*.6f))}
        Spacer(Modifier.width(10.dp))
        BasicTextField(value,onValueChange,Modifier.weight(1f).onFocusChanged{focused=it.isFocused},singleLine=true,textStyle=TextStyle(color=fg.text,fontWeight=FontWeight.Bold),decorationBox={inner->if(value.isBlank())Text("Busca una app o su paquete",color=fg.textSubtle);inner()})
        if(value.isNotBlank()) RuleSearchClear { onValueChange("") }
    }
}

@Composable
internal fun RulesSearchAndFilter(
    query:String,
    categoryFilter:String?,
    onQueryChanged:(String)->Unit,
    onFilterChanged:(String?)->Unit
){
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement=Arrangement.spacedBy(9.dp)){
        Row(horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.weight(1f)){RuleSearchInstrument(query,onQueryChanged)}
            RulesFilterButton(categoryFilter,expanded){expanded=!expanded}
        }
        AnimatedVisibility(
            visible=expanded,
            enter=fadeIn(tween(300))+expandVertically(tween(440,easing=FastOutSlowInEasing)),
            exit=fadeOut(tween(220))+shrinkVertically(tween(340,easing=FastOutSlowInEasing))
        ){
            RuleFilterRail(categoryFilter,onFilterChanged)
        }
    }
}

@Composable
private fun RulesFilterButton(filter:String?,expanded:Boolean,onClick:()->Unit){
    val fg=LocalFocusGatePalette.current
    val tone=profileAccentV61(fg)
    val interaction=remember{MutableInteractionSource()}
    val held by interaction.collectIsPressedAsState()
    val active=filter!=null
    Box(
        Modifier.size(62.dp).graphicsLayer{scaleX=if(held)1.07f else 1f;scaleY=scaleX}
            .clip(RoundedCornerShape(23.dp))
            .background(if(active)tone.copy(alpha=.17f) else profileGlassV61(fg,.62f))
            .border(1.dp,tone.copy(alpha=if(active).68f else .24f),RoundedCornerShape(23.dp))
            .clickable(interactionSource=interaction,indication=null,onClick=onClick)
            .semantics{contentDescription=if(expanded)"Cerrar filtros" else "Filtrar por categoría"},
        contentAlignment=Alignment.Center
    ){
        Canvas(Modifier.size(31.dp).graphicsLayer{rotationZ=if(expanded)180f else 0f}){
            val sw=1.9.dp.toPx()
            val squeeze=if(held).07f else 0f
            drawLine(tone,Offset(size.width*(.16f-squeeze),size.height*.26f),Offset(size.width*(.84f+squeeze),size.height*.26f),sw,StrokeCap.Round)
            drawLine(tone,Offset(size.width*(.27f-squeeze),size.height*.50f),Offset(size.width*(.73f+squeeze),size.height*.50f),sw,StrokeCap.Round)
            drawLine(tone,Offset(size.width*(.39f-squeeze),size.height*.74f),Offset(size.width*(.61f+squeeze),size.height*.74f),sw,StrokeCap.Round)
            if(active)drawCircle(tone,2.4.dp.toPx(),Offset(size.width*.82f,size.height*.18f))
        }
    }
}

@Composable
private fun RuleFilterRail(current:String?,onSelected:(String?)->Unit){
    LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(horizontal=2.dp)){
        item("all"){RuleFilterChoice("Todas",null,current==null,onSelected)}
        item("free"){RuleFilterChoice("Libre",AppRulesUiState.FREE_FILTER,current==AppRulesUiState.FREE_FILTER,onSelected)}
        items(FocusCategory.entries,key={it.id}){category->RuleFilterChoice(category.label,category.id,current==category.id,onSelected,category)}
    }
}

@Composable
private fun RuleFilterChoice(label:String,key:String?,selected:Boolean,onSelected:(String?)->Unit,category:FocusCategory?=null){
    val fg=LocalFocusGatePalette.current
    val tone=if(key==null)profileAccentV61(fg) else ruleCategoryTone(category)
    val interaction=remember{MutableInteractionSource()}
    val held by interaction.collectIsPressedAsState()
    Row(
        Modifier.height(42.dp).graphicsLayer{scaleX=if(held)1.05f else 1f;scaleY=scaleX}
            .clip(RoundedCornerShape(18.dp))
            .background(if(selected)tone.copy(alpha=.19f) else profileGlassV61(fg,.54f))
            .border(1.dp,tone.copy(alpha=if(selected).72f else .25f),RoundedCornerShape(18.dp))
            .clickable(interactionSource=interaction,indication=null){onSelected(key)}
            .padding(horizontal=12.dp),
        verticalAlignment=Alignment.CenterVertically
    ){
        if(key!=null){
            PassIconV23(rulePassKind(category),tone,Modifier.size(23.dp),selected=selected,pressed=held)
            Spacer(Modifier.width(6.dp))
        }
        Text(label,color=if(selected)tone else fg.textMuted,style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.Black)
    }
}

@Composable private fun RuleSearchClear(onClick:()->Unit){val fg=LocalFocusGatePalette.current;val interaction=remember{MutableInteractionSource()};val held by interaction.collectIsPressedAsState();Box(Modifier.size(42.dp),contentAlignment=Alignment.Center){Canvas(Modifier.size(24.dp).graphicsLayer{scaleX=if(held)1.16f else 1f;scaleY=scaleX;rotationZ=if(held)8f else 0f}.clickable(interactionSource=interaction,indication=null,onClick=onClick)){val sw=1.9.dp.toPx();val d=if(held).08f else 0f;drawCircle(fg.textMuted.copy(alpha=.10f+if(held).12f else 0f),size.minDimension*.48f);drawLine(fg.textMuted,Offset(size.width*(.30f-d),size.height*(.30f-d)),Offset(size.width*(.70f+d),size.height*(.70f+d)),sw,StrokeCap.Round);drawLine(fg.textMuted,Offset(size.width*(.70f+d),size.height*(.30f-d)),Offset(size.width*(.30f-d),size.height*(.70f+d)),sw,StrokeCap.Round)}}}

@Composable
internal fun RulesNotice(text:String,danger:Boolean){
    val fg=LocalFocusGatePalette.current;val tone=if(danger)fg.danger else if(text.contains("aplicados",true))fg.success else fg.warning
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(tone.copy(alpha=.09f)).border(1.dp,tone.copy(alpha=.28f),RoundedCornerShape(20.dp)).padding(12.dp),verticalAlignment=Alignment.CenterVertically){
        Canvas(Modifier.size(25.dp)){val sw=1.8.dp.toPx();drawCircle(tone,size.width*.34f,style=Stroke(sw));drawLine(tone,Offset(center.x,size.height*.29f),Offset(center.x,size.height*.54f),sw,StrokeCap.Round);drawCircle(tone,1.5.dp.toPx(),Offset(center.x,size.height*.70f))}
        Spacer(Modifier.width(10.dp));Text(text,color=tone,style=MaterialTheme.typography.bodySmall,fontWeight=FontWeight.Bold)
    }
}

@Composable internal fun RulesCatalogHeading(count:Int,filtered:Boolean){val fg=LocalFocusGatePalette.current;Row(Modifier.fillMaxWidth().padding(horizontal=4.dp,vertical=4.dp),horizontalArrangement=Arrangement.SpaceBetween){Text(if(filtered)"RESULTADOS" else "CATÁLOGO",color=profileAccentV61(fg),style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Black);Text("$count APPS",color=fg.textMuted,style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Black)}}

@Composable
internal fun AppRuleInstrument(app:AppRule,expanded:Boolean,onToggleExpanded:()->Unit,onCategorySelected:(FocusCategory?)->Unit){
    val fg=LocalFocusGatePalette.current;val context=LocalContext.current
    var icon by remember(app.packageName){mutableStateOf<ImageBitmap?>(AppIconCache.get(app.packageName))}
    LaunchedEffect(app.packageName){if(icon==null)icon=withContext(Dispatchers.IO){AppIconCache.load(context.applicationContext,app.packageName)}}
    val interaction=remember{MutableInteractionSource()};val held by interaction.collectIsPressedAsState();val tap=remember{Animatable(0f)};val scope=rememberCoroutineScope();val reaction=maxOf(if(held)1f else 0f,tap.value);val changed=app.savedCategory!=app.draftCategory
    val trigger:()->Unit={onToggleExpanded();scope.launch{tap.snapTo(0f);tap.animateTo(1f,tween(430,easing=FastOutSlowInEasing));tap.animateTo(0f,tween(280))}}
    val tone=when{app.isProtected->fg.success;changed->fg.warning;app.draftCategory!=null->profileAccentV61(fg);else->fg.textMuted}
    Column(Modifier.fillMaxWidth().graphicsLayer{scaleX=1f+reaction*.025f;scaleY=1f+reaction*.025f;translationY=-reaction*3f}
        .clip(RoundedCornerShape(27.dp)).background(Brush.verticalGradient(listOf(profileSurfaceV61(fg,.78f),profileGlassV61(fg,.48f))))
        .border(1.dp,tone.copy(alpha=if(held).62f else .24f),RoundedCornerShape(27.dp))
        .clickable(interactionSource=interaction,indication=null,onClick=trigger).padding(13.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.size(54.dp),contentAlignment=Alignment.Center){Box(Modifier.size(44.dp).graphicsLayer{scaleX=1f+reaction*.16f;scaleY=scaleX;rotationZ=reaction*3f}.clip(RoundedCornerShape(15.dp)).background(tone.copy(alpha=.10f+reaction*.10f)).border(1.dp,tone.copy(alpha=.24f+reaction*.32f),RoundedCornerShape(15.dp)),contentAlignment=Alignment.Center){if(icon!=null)Image(icon!!,app.label,Modifier.size(32.dp)) else Text(app.label.take(1),color=fg.text,fontWeight=FontWeight.Black)}}
            Spacer(Modifier.width(11.dp));Column(Modifier.weight(1f)){Text(app.label,color=fg.text,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Black,maxLines=1);Text(when{app.isProtected->"ESENCIAL · SIEMPRE LIBRE";changed->"CAMBIO PENDIENTE";app.draftCategory!=null->app.draftCategory?.label?.uppercase().orEmpty();else->"FUERA DEL PERÍMETRO"},color=tone,style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Black,maxLines=1)}
            RuleCategoryGlyph(app.draftCategory,tone,expanded,reaction>0f)
        }
        AnimatedVisibility(expanded,enter=fadeIn(tween(360))+expandVertically(tween(480,easing=FastOutSlowInEasing)),exit=fadeOut(tween(220))+shrinkVertically(tween(360))){
            Column{Spacer(Modifier.height(12.dp));Text(app.packageName,color=fg.textSubtle,style=MaterialTheme.typography.bodySmall,maxLines=1);Spacer(Modifier.height(12.dp));if(app.isProtected)Text("FocusGate necesita esta app fuera de cualquier bloqueo.",color=fg.success,style=MaterialTheme.typography.bodySmall,fontWeight=FontWeight.Bold) else RuleCategoryRail(app.draftCategory,onCategorySelected)}
        }
    }
}

@Composable private fun RuleCategoryGlyph(category:FocusCategory?,tone:Color,expanded:Boolean,held:Boolean){
    val fg=LocalFocusGatePalette.current
    val categoryTone=ruleCategoryTone(category)
    val turn by animateFloatAsState(if(expanded)1f else 0f,tween(420,easing=FastOutSlowInEasing),label="rule-card-chevron")
    Box(Modifier.size(52.dp),contentAlignment=Alignment.Center){
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(16.dp))
                .background(categoryTone.copy(alpha=.10f+if(held).08f else 0f))
                .border(1.dp,categoryTone.copy(alpha=.28f+if(held).28f else 0f),RoundedCornerShape(16.dp)),
            contentAlignment=Alignment.Center
        ){
            PassIconV23(
                kind=rulePassKind(category),
                tone=categoryTone,
                modifier=Modifier.size(34.dp),
                selected=category!=null,
                pressed=held
            )
        }
        Canvas(Modifier.align(Alignment.BottomEnd).size(18.dp).graphicsLayer{rotationZ=turn*90f}){
            drawCircle(fg.surfaceHigh,size.minDimension*.48f)
            drawCircle(tone.copy(alpha=.46f),size.minDimension*.46f,style=Stroke(1.dp.toPx()))
            val sw=1.7.dp.toPx()
            drawLine(tone,Offset(size.width*.40f,size.height*.30f),Offset(size.width*.62f,size.height*.50f),sw,StrokeCap.Round)
            drawLine(tone,Offset(size.width*.62f,size.height*.50f),Offset(size.width*.40f,size.height*.70f),sw,StrokeCap.Round)
        }
    }
}

@Composable private fun RuleCategoryRail(current:FocusCategory?,onSelected:(FocusCategory?)->Unit){LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){item{RuleCategoryChoice(null,current==null){onSelected(null)}};items(FocusCategory.entries,key={it.id}){category->RuleCategoryChoice(category,current==category){onSelected(category)}}}}

@Composable private fun RuleCategoryChoice(category:FocusCategory?,selected:Boolean,onClick:()->Unit){val fg=LocalFocusGatePalette.current;val tone=ruleCategoryTone(category);val interaction=remember{MutableInteractionSource()};val held by interaction.collectIsPressedAsState();val tap=remember{Animatable(0f)};val scope=rememberCoroutineScope();val reaction=maxOf(if(held)1f else 0f,tap.value);val trigger:()->Unit={scope.launch{tap.snapTo(0f);tap.animateTo(1f,tween(1040,easing=FastOutSlowInEasing));tap.animateTo(0f,tween(300))};scope.launch{delay(420);onClick()}};Column(Modifier.width(82.dp).height(78.dp).graphicsLayer{scaleX=1f+reaction*.10f;scaleY=1f+reaction*.10f;translationY=-reaction*5f}.clip(RoundedCornerShape(22.dp)).background(if(selected)tone.copy(alpha=.18f+reaction*.08f) else fg.surfaceGlass).border(1.dp,tone.copy(alpha=(if(selected).68f else .28f)+reaction*.22f),RoundedCornerShape(22.dp)).clickable(interactionSource=interaction,indication=null,onClick=trigger).semantics{contentDescription=category?.label?:"Libre"}.padding(7.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){PassIconV23(kind=rulePassKind(category),tone=tone,modifier=Modifier.size(38.dp),selected=selected||reaction>0f,pressed=reaction>0f);Spacer(Modifier.height(3.dp));Text(category?.label?:"Libre",color=tone,style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Black,maxLines=1)}}

private fun rulePassKind(category:FocusCategory?):String=when(category){null->"free";FocusCategory.STREAMING->"streaming";FocusCategory.GAMING->"gaming";FocusCategory.SHOPPING->"shopping";FocusCategory.SOCIAL->"social";FocusCategory.NSFW->"nsfw";FocusCategory.OTHER->"other"}

private fun ruleCategoryTone(category:FocusCategory?):Color=when(category){null->Color(0xFFA3BE8C);FocusCategory.STREAMING->Color(0xFF81A1C1);FocusCategory.GAMING->Color(0xFFB48EAD);FocusCategory.SHOPPING->Color(0xFFEBCB8B);FocusCategory.SOCIAL->Color(0xFF88C0D0);FocusCategory.NSFW->Color(0xFFD16BA5);FocusCategory.OTHER->Color(0xFF5E81AC)}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.RuleGlyph(category:FocusCategory?,tone:Color){val sw=1.8.dp.toPx();when(category){null->{drawLine(tone,Offset(size.width*.20f,size.height*.50f),Offset(size.width*.80f,size.height*.50f),sw,StrokeCap.Round)};FocusCategory.SHOPPING->{drawLine(tone,Offset(size.width*.17f,size.height*.25f),Offset(size.width*.29f,size.height*.66f),sw);drawLine(tone,Offset(size.width*.29f,size.height*.66f),Offset(size.width*.76f,size.height*.66f),sw);drawCircle(tone,2.dp.toPx(),Offset(size.width*.38f,size.height*.78f));drawCircle(tone,2.dp.toPx(),Offset(size.width*.69f,size.height*.78f))};FocusCategory.SOCIAL->{drawCircle(tone,size.width*.12f,Offset(size.width*.35f,size.height*.34f),style=Stroke(sw));drawCircle(tone,size.width*.12f,Offset(size.width*.67f,size.height*.34f),style=Stroke(sw));drawArc(tone,205f,130f,false,Offset(size.width*.13f,size.height*.48f),androidx.compose.ui.geometry.Size(size.width*.44f,size.height*.34f),style=Stroke(sw));drawArc(tone,205f,130f,false,Offset(size.width*.43f,size.height*.48f),androidx.compose.ui.geometry.Size(size.width*.44f,size.height*.34f),style=Stroke(sw))};FocusCategory.STREAMING->{val p=Path().apply{moveTo(size.width*.32f,size.height*.20f);lineTo(size.width*.76f,size.height*.50f);lineTo(size.width*.32f,size.height*.80f);close()};drawPath(p,tone,style=Stroke(sw))};FocusCategory.GAMING->{drawRoundRect(tone,Offset(size.width*.13f,size.height*.30f),androidx.compose.ui.geometry.Size(size.width*.74f,size.height*.46f),androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()),style=Stroke(sw));drawLine(tone,Offset(size.width*.31f,size.height*.43f),Offset(size.width*.31f,size.height*.63f),sw);drawLine(tone,Offset(size.width*.22f,size.height*.53f),Offset(size.width*.40f,size.height*.53f),sw);drawCircle(tone,2.dp.toPx(),Offset(size.width*.68f,size.height*.49f));drawCircle(tone,2.dp.toPx(),Offset(size.width*.76f,size.height*.59f))};FocusCategory.NSFW->{val p=Path().apply{moveTo(size.width*.5f,size.height*.12f);lineTo(size.width*.84f,size.height*.5f);lineTo(size.width*.5f,size.height*.88f);lineTo(size.width*.16f,size.height*.5f);close()};drawPath(p,tone,style=Stroke(sw));drawCircle(tone,2.dp.toPx())};FocusCategory.OTHER->{repeat(3){i->drawCircle(tone,2.4.dp.toPx(),Offset(size.width*(.28f+i*.22f),size.height*.5f))}}}}

@Composable
internal fun RulesCommandDock(changed:Int,canApply:Boolean,status:RulesApplyStatus,discard:()->Unit,seal:()->Unit){val fg=LocalFocusGatePalette.current;Row(Modifier.fillMaxWidth().height(70.dp).clip(RoundedCornerShape(26.dp)).background(profileSurfaceV61(fg,.92f)).border(1.dp,profileAccentV61(fg).copy(alpha=.22f),RoundedCornerShape(26.dp)).padding(7.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){RulesDiscardButton(changed>0,discard,Modifier.weight(.72f));RulesSealButton(changed,canApply,status,seal,Modifier.weight(1.28f))}}

@Composable private fun RulesDiscardButton(enabled:Boolean,onClick:()->Unit,modifier:Modifier){val fg=LocalFocusGatePalette.current;val interaction=remember{MutableInteractionSource()};val held by interaction.collectIsPressedAsState();Row(modifier.fillMaxHeight().graphicsLayer{scaleX=if(held).96f else 1f;scaleY=if(held).96f else 1f}.clip(RoundedCornerShape(20.dp)).background(fg.surfaceGlass).clickable(enabled=enabled,interactionSource=interaction,indication=null,onClick=onClick),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){Canvas(Modifier.size(21.dp)){val tone=if(enabled)fg.textMuted else fg.textSubtle;val sw=2.dp.toPx();val d=if(held).08f else 0f;drawLine(tone,Offset(size.width*(.25f-d),size.height*(.25f-d)),Offset(size.width*(.75f+d),size.height*(.75f+d)),sw,StrokeCap.Round);drawLine(tone,Offset(size.width*(.75f+d),size.height*(.25f-d)),Offset(size.width*(.25f-d),size.height*(.75f+d)),sw,StrokeCap.Round)};Spacer(Modifier.width(7.dp));Text("Descartar",color=if(enabled)fg.textMuted else fg.textSubtle,fontWeight=FontWeight.Black,style=MaterialTheme.typography.labelMedium)}}

@Composable private fun RulesSealButton(changed:Int,enabled:Boolean,status:RulesApplyStatus,onClick:()->Unit,modifier:Modifier){val fg=LocalFocusGatePalette.current;val tone=profileAccentV61(fg);val interaction=remember{MutableInteractionSource()};val held by interaction.collectIsPressedAsState();val working=status==RulesApplyStatus.APPLYING;Row(modifier.fillMaxHeight().graphicsLayer{scaleX=if(held)1.035f else 1f;scaleY=if(held)1.035f else 1f}.clip(RoundedCornerShape(20.dp)).background(Brush.horizontalGradient(listOf(tone.copy(alpha=.27f),fg.surfaceHigh,tone.copy(alpha=.16f)))).border(1.dp,tone.copy(alpha=if(held).72f else .38f),RoundedCornerShape(20.dp)).clickable(enabled=enabled&&!working,interactionSource=interaction,indication=null,onClick=onClick).padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){RulesSealGlyph(status,held,tone);Spacer(Modifier.width(8.dp));Text(when(status){RulesApplyStatus.APPLYING->"Sellando…";RulesApplyStatus.SUCCESS->"Perímetro sellado";RulesApplyStatus.ERROR->"Reintentar";else->if(changed==0)"Sin cambios" else "Sellar $changed"},color=if(enabled||status!=RulesApplyStatus.IDLE)tone else fg.textSubtle,fontWeight=FontWeight.Black,style=MaterialTheme.typography.labelLarge)}}

@Composable private fun RulesSealGlyph(status:RulesApplyStatus,held:Boolean,tone:Color){val spin=rememberInfiniteTransition(label="seal-spin");val angle by spin.animateFloat(0f,360f,infiniteRepeatable(tween(1200,easing=LinearEasing)),label="seal-angle");Canvas(Modifier.size(26.dp).graphicsLayer{rotationZ=if(status==RulesApplyStatus.APPLYING)angle else 0f;scaleX=if(held)1.15f else 1f;scaleY=scaleX}){val sw=2.dp.toPx();when(status){RulesApplyStatus.SUCCESS->{drawLine(tone,Offset(size.width*.17f,size.height*.53f),Offset(size.width*.42f,size.height*.76f),sw,StrokeCap.Round);drawLine(tone,Offset(size.width*.42f,size.height*.76f),Offset(size.width*.83f,size.height*.25f),sw,StrokeCap.Round)};RulesApplyStatus.APPLYING->drawArc(tone,-70f,260f,false,style=Stroke(sw,cap=StrokeCap.Round));else->{drawCircle(tone,size.width*.32f,style=Stroke(sw));drawCircle(tone,size.width*.11f);drawArc(tone.copy(alpha=.55f),-65f,130f,false,style=Stroke(sw*.7f,cap=StrokeCap.Round))}}}}

@Composable internal fun RulesCatalogScanner(){val fg=LocalFocusGatePalette.current;val scan=rememberInfiniteTransition(label="catalog-scan");val p by scan.animateFloat(0f,1f,infiniteRepeatable(tween(1500,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="catalog-scan-p");Row(Modifier.fillMaxWidth().height(90.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){Canvas(Modifier.size(38.dp)){val tone=profileAccentV61(fg);repeat(3){i->val y=size.height*(.25f+i*.25f);drawCircle(tone,2.dp.toPx(),Offset(size.width*(.20f+p*.10f),y));drawLine(tone,Offset(size.width*.35f,y),Offset(size.width*(.72f+p*.08f),y),1.8.dp.toPx(),StrokeCap.Round)}};Spacer(Modifier.width(12.dp));Text("Reconociendo aplicaciones…",color=fg.textMuted,fontWeight=FontWeight.Bold)}}

@Composable internal fun RulesEmptyCatalog(filtered:Boolean){val fg=LocalFocusGatePalette.current;Column(Modifier.fillMaxWidth().height(150.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){Canvas(Modifier.size(48.dp)){val tone=fg.textMuted;drawCircle(tone,size.width*.30f,style=Stroke(2.dp.toPx()));drawLine(tone,Offset(size.width*.62f,size.height*.62f),Offset(size.width*.84f,size.height*.84f),2.dp.toPx(),StrokeCap.Round)};Spacer(Modifier.height(10.dp));Text(if(filtered)"Ninguna app coincide" else "El catálogo está vacío",color=fg.textMuted,fontWeight=FontWeight.Black)}}
