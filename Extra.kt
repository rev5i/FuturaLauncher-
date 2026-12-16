package com.futura.launcher

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun Modifier.pressable(onClick: () -> Unit): Modifier = pressable(onClick, null)
