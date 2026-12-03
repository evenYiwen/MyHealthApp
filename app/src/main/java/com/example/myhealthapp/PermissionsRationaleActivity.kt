package com.example.myhealthapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.myhealthapp.ui.components.HealthCard
import com.example.myhealthapp.ui.theme.HealthBackground
import com.example.myhealthapp.ui.theme.MyHealthAppTheme

class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyHealthAppTheme {
                PrivacyPolicyContent(onClose = { finish() })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrivacyPolicyContent(onClose: () -> Unit) {
    Scaffold(
        containerColor = HealthBackground,
        topBar = {
            TopAppBar(title = { Text("Health Connect 隐私与数据说明") })
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            HealthCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "我们如何读取与使用你的健康数据",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "本应用通过 Android Health Connect 仅读取你在 Garmin 等设备中同步的以下只读健康指标：\n\n" +
                        "• 步数 (Steps)\n" +
                        "• 活动消耗热量 (Active Calories Burned)\n" +
                        "• 总消耗热量 (Total Calories Burned)\n" +
                        "• 睡眠时长 (Sleep Sessions)\n" +
                        "• 静息心率 (Resting Heart Rate)\n" +
                        "• 心率 (Heart Rate，仅在静息心率为空时读取今日最低心率作为备用)\n\n" +
                        "数据用途说明：\n" +
                        "1. 所有数据均保存在你的本地 Room 数据库中，用于「今日概览」与「7日趋势」展示。\n" +
                        "2. 仅在你主动配置 Gemini API Key 并触发「AI 每日教练建议」时，将当日汇总数值作为上下文发往 Gemini 接口生成个性化建议。\n" +
                        "3. 本应用不会将你的健康数据上传至任何第三方商业服务器或用于广告用途。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = onClose,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("我已知晓并返回")
            }
        }
    }
}
