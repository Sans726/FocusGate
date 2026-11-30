package com.cherry.focusgate.presentation.status

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.cherry.focusgate.FocusGateThemeId
import com.cherry.focusgate.LocalFocusGatePalette
import com.cherry.focusgate.narrative.*
import com.cherry.focusgate.presentation.theme.SakuraBloomProfile
import com.cherry.focusgate.presentation.theme.SakuraWashiInfectionOverlay
import com.cherry.focusgate.presentation.theme.LocalNarrativeAmbientState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Sparse, pointer-transparent evidence that integrity loss crossed scenes. */
@Composable
fun NarrativeAmbientOverlay(modifier: Modifier = Modifier) {
    val fg=LocalFocusGatePalette.current
    val ambient=LocalNarrativeAmbientState.current
    val mode=ambient.mode
    val snapshot=ambient.snapshot
    val stage=when(mode){NarrativeMode.OFF->0;NarrativeMode.VEILED->(snapshot.stage.index-1).coerceAtLeast(0);NarrativeMode.RAW->snapshot.stage.index}
    if(fg.id==FocusGateThemeId.SAKURA_WASHI){
        SakuraWashiInfectionOverlay(
            profile=remember(snapshot,mode){SakuraBloomProfile.from(snapshot,mode)},
            palette=fg,
            modifier=modifier.fillMaxSize()
        )
        return
    }
    if(stage<2)return
    val cycle=rememberInfiniteTransition(label="global-integrity-cycle")
    val phase by cycle.animateFloat(0f,(PI*2).toFloat(),infiniteRepeatable(tween(16000,easing=LinearEasing)),label="global-integrity-phase")
    val alpha=(.018f+stage*.009f).coerceAtMost(.065f)
    Canvas(modifier.fillMaxSize()){
        when(fg.id){
            FocusGateThemeId.NIGHTCORE->{
                val nodes=(stage*2+2).coerceAtMost(12)
                val positions=List(nodes){i->Offset(size.width*((i*43+11)%97)/100f,size.height*((i*67+9)%93)/100f)}
                positions.zipWithNext().forEachIndexed{i,(a,b)->
                    val thread=Path().apply{moveTo(a.x,a.y);quadraticBezierTo((a.x+b.x)*.5f+sin(phase+i)*18.dp.toPx(),(a.y+b.y)*.5f,b.x,b.y)}
                    drawPath(thread,fg.danger.copy(alpha=alpha),style=Stroke(1.dp.toPx(),cap=StrokeCap.Round))
                }
                positions.forEachIndexed{i,p->
                    val breathe=1f+kotlin.math.abs(sin(phase*.23f+i))*.25f
                    drawCircle(fg.danger.copy(alpha=alpha*2.2f),(1.2f+i%3*.5f).dp.toPx()*breathe,p)
                }
            }
            FocusGateThemeId.NORD_DARK->{
                repeat(stage.coerceAtMost(5)){i->
                    val root=Path().apply{moveTo(size.width*(.04f+i*.23f),size.height);cubicTo(size.width*(.13f+i*.19f),size.height*.80f,size.width*(.02f+i*.24f)+sin(phase*.12f+i)*10.dp.toPx(),size.height*.56f,size.width*(.16f+i*.17f),size.height*(.31f-i*.025f))}
                    drawPath(root,fg.shadow.copy(alpha=alpha*2.4f),style=Stroke((1.1f+i*.18f).dp.toPx(),cap=StrokeCap.Round))
                }
            }
            FocusGateThemeId.NORD_LIGHT->{
                repeat(stage*2){i->
                    val p=Offset(size.width*((i*47+18)%94)/100f+sin(phase*(.08f+i*.002f))*9.dp.toPx(),size.height*((i*29+14)%88)/100f+cos(phase*(.07f+i*.003f))*13.dp.toPx())
                    drawCircle(fg.danger.copy(alpha=alpha*.8f),(4+i%3*2).dp.toPx(),p,style=Stroke(.8.dp.toPx()))
                    drawCircle(fg.shadow.copy(alpha=alpha*.55f),(1+i%2).dp.toPx(),p)
                }
            }
            FocusGateThemeId.EVERFOREST->{
                repeat(stage*3){i->
                    val x=size.width*((i*31+7)%96)/100f+sin(phase*(.09f+i*.004f)+i)*17.dp.toPx()
                    val y=size.height*((i*53+12)%91)/100f+cos(phase*(.07f+i*.006f)+i*1.4f)*21.dp.toPx()
                    val glow=.45f+.55f*kotlin.math.abs(sin(phase*.21f+i*1.8f))
                    drawCircle(fg.pass.copy(alpha=alpha*2.8f*glow),(1.1f+i%3*.45f).dp.toPx(),Offset(x,y))
                    if(i<stage){drawCircle(fg.danger.copy(alpha=alpha),(5+i).dp.toPx(),Offset(x,y),style=Stroke(.7.dp.toPx()))}
                }
            }
            FocusGateThemeId.SAKURA_WASHI->Unit
        }
    }
}
