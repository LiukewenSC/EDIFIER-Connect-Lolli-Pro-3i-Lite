package com.kewen.pureheadphone

import androidx.compose.runtime.Composable
import com.kewen.pureheadphone.ui.ConsoleApp

/** 应用界面入口：委托给 C1 一屏控制台壳层（ui.ConsoleApp）。 */
@Composable
fun PureHeadphoneApp(viewModel: AppViewModel) {
    ConsoleApp(viewModel)
}
