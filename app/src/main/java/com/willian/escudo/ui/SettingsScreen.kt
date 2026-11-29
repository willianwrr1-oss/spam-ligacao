package com.willian.escudo.ui

import android.app.role.RoleManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.willian.escudo.data.Store

@Composable
fun SettingsScreen(tick: Int = 0) {
    val ctx = LocalContext.current
    val st by Store.settings.collectAsState()
    val cs = MaterialTheme.colorScheme
    var meuNumero by remember { mutableStateOf(st.myNumber) }
    var discador by remember(tick) { mutableStateOf(papelRetido(ctx, RoleManager.ROLE_DIALER)) }
    val papelLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        discador = papelRetido(ctx, RoleManager.ROLE_DIALER)
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenHeader("Ajustes") }

        item { SectionLabel("Aparência") }
        item {
            AppCard {
                Text("Tema", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Sistema", "Claro", "Escuro", "AMOLED").forEachIndexed { i, nome ->
                        Chip(nome, st.themeMode == i, { Store.updateSettings { it.copy(themeMode = i) } })
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("Cor de destaque", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Accents.forEachIndexed { i, a ->
                        val marcado = st.accent == i && !st.dynamicColor
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(a.claroPrimaria)
                                .then(
                                    if (marcado) Modifier.border(3.dp, cs.onSurface, CircleShape) else Modifier
                                )
                                .clickable {
                                    Store.updateSettings { it.copy(accent = i, dynamicColor = false) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (marcado) {
                                Icon(Icons.Filled.Check, contentDescription = a.nome, tint = Color.White)
                            }
                        }
                    }
                }
                if (Build.VERSION.SDK_INT >= 31) {
                    Spacer(Modifier.height(8.dp))
                    SwitchRow(
                        title = "Cores do sistema",
                        subtitle = "Usa as cores do papel de parede (Material You)",
                        checked = st.dynamicColor,
                        onChange = { v -> Store.updateSettings { it.copy(dynamicColor = v) } }
                    )
                }
            }
        }

        item { SectionLabel("Telefone") }
        item {
            AppCard {
                Text(
                    if (discador) "Chamadas PRO é o app de telefone padrão" else "Chamadas PRO não é o telefone padrão",
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Como telefone padrão, o Chamadas PRO atende e faz ligações, mostra os recentes e salva contatos na conta Google.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                if (!discador) {
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = {
                        intentPapel(ctx, RoleManager.ROLE_DIALER)?.let { papelLauncher.launch(it) }
                    }) { Text("Definir como padrão") }
                }
            }
        }

        item { SectionLabel("Proteção") }
        item {
            AppCard {
                SwitchRow(
                    title = "Liberar contatos",
                    subtitle = "Quem está na agenda nunca é filtrado",
                    checked = st.allowContacts,
                    onChange = { v -> Store.updateSettings { it.copy(allowContacts = v) } }
                )
                SwitchRow(
                    title = "Avisar chamadas bloqueadas",
                    subtitle = "Mostra uma notificação a cada bloqueio",
                    checked = st.notifyBlocked,
                    onChange = { v -> Store.updateSettings { it.copy(notifyBlocked = v) } }
                )
                SwitchRow(
                    title = "Esconder bloqueadas do telefone",
                    subtitle = "Não deixa a chamada bloqueada no registro do discador",
                    checked = st.hideBlockedFromLog,
                    onChange = { v -> Store.updateSettings { it.copy(hideBlockedFromLog = v) } }
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = meuNumero,
                    onValueChange = { v ->
                        meuNumero = v
                        Store.updateSettings { it.copy(myNumber = v.trim()) }
                    },
                    label = { Text("Meu número (com DDD)") },
                    supportingText = { Text("Usado na regra \"Parecido com o meu\"") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item { SectionLabel("Sobre") }
        item {
            AppCard {
                Text("Chamadas PRO 1.5.2", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Tudo roda no seu aparelho: regras, histórico e contatos não saem do celular.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "A regra \"Verificação falhou\" só funciona quando a operadora envia a verificação da chamada ao Android. Sem esse dado, números falsificados são pegos pelo comportamento (números parecidos, insistência, parecido com o seu).",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }
}
