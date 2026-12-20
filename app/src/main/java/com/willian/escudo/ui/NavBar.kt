package com.willian.escudo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class ItemNav(val nome: String, val icone: ImageVector, val indice: Int, val selo: Boolean = false)

/**
 * Barra inferior flutuante: cantos arredondados, sombra e o botão central
 * (Teclado) em destaque. Os itens vêm na ordem em que aparecem; o do meio é o destaque.
 */
@Composable
fun BarraFlutuante(itens: List<ItemNav>, atual: Int, aoEscolher: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val forma = RoundedCornerShape(28.dp)
    val meio = itens.size / 2
    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .shadow(14.dp, forma)
                .clip(forma)
                .background(cs.surfaceContainerHigh)
                .border(1.dp, cs.outlineVariant, forma)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            itens.forEachIndexed { pos, item ->
                val sel = atual == item.indice
                if (pos == meio) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (sel) cs.primary else cs.surfaceContainerHighest)
                            .clickable { aoEscolher(item.indice) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            item.icone,
                            contentDescription = item.nome,
                            tint = if (sel) cs.onPrimary else cs.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else {
                    val cor by animateColorAsState(
                        if (sel) cs.primary else cs.onSurfaceVariant,
                        label = "navCor"
                    )
                    Column(
                        Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { aoEscolher(item.indice) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box {
                            Icon(item.icone, contentDescription = item.nome, tint = cor, modifier = Modifier.size(22.dp))
                            if (item.selo) {
                                Box(Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-6).dp)) { SeloUpdate(13.dp) }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            item.nome,
                            color = cor,
                            fontSize = 11.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
