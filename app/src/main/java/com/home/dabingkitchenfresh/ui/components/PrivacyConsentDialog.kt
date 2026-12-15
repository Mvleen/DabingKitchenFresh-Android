package com.home.dabingkitchenfresh.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.home.dabingkitchenfresh.ui.theme.KitchenTheme

enum class LegalDocType(val title: String) {
    PRIVACY("隐私政策"),
    TERMS("用户协议")
}

/**
 * 首次启动《用户协议与隐私政策》合规同意门禁（小米应用商店 / 工信部合规必备）：
 * - 用户明确点击「同意并继续」前，应用不发起任何网络请求、不读取设备标识、不弹出系统权限窗；
 * - 支持直接点开完整《隐私政策》与《用户协议》正文；点击「暂不同意并退出」平滑关闭应用。
 */
@Composable
fun PrivacyConsentGateScreen(
    onAgree: () -> Unit,
    onDeclineAndExit: () -> Unit
) {
    val semantic = KitchenTheme.colors
    var readingDoc by remember { mutableStateOf<LegalDocType?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(semantic.groupedBackground)
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = semantic.cardSurface,
            border = BorderStroke(1.dp, semantic.cardBorder),
            shadowElevation = if (semantic.isDark) 0.dp else 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(semantic.warmOrange.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = semantic.warmOrange,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "欢迎使用「大饼鲜厨记」",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "用户协议与隐私保护指引",
                            style = MaterialTheme.typography.labelMedium,
                            color = semantic.secondaryText
                        )
                    }
                }

                Text(
                    text = "我们深知个人信息保护的重要性。在开始使用前，请阅读以下核心说明：",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = semantic.subtleFill,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PrivacyBullet("纯本地优先：你的菜谱、冰箱库存、买菜清单与实拍图默认全部存储在手机本地，无需注册账号，无广告与行为追踪。")
                        PrivacyBullet("按需申请权限：相机仅在「拍照识菜/拍实拍图」时申请；通知仅在「启动计时器/开启每日提醒」时申请，拒绝不影响基础使用。")
                        PrivacyBullet("免费本机识图：默认采用本机离线模型识别食材，照片不上传任何服务器；仅当你主动配置自定义 AI 接口时才会按需联网。")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "查看完整 ",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.secondaryText
                    )
                    Text(
                        text = "《隐私政策》",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = semantic.warmOrange,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { readingDoc = LegalDocType.PRIVACY }
                            .padding(horizontal = 3.dp, vertical = 2.dp)
                    )
                    Text(
                        text = " 与 ",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.secondaryText
                    )
                    Text(
                        text = "《用户协议》",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = semantic.warmOrange,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { readingDoc = LegalDocType.TERMS }
                            .padding(horizontal = 3.dp, vertical = 2.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onAgree,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = semantic.warmOrange,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("同意并进入厨房", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }

                    TextButton(
                        onClick = onDeclineAndExit,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "暂不同意并退出",
                            color = semantic.secondaryText,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    val activeDoc = readingDoc
    if (activeDoc != null) {
        LegalDocumentDialog(
            docType = activeDoc,
            onDismiss = { readingDoc = null }
        )
    }
}

@Composable
private fun PrivacyBullet(text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(KitchenTheme.colors.freshGreen)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * 完整内置《隐私政策》与《用户协议》阅读弹窗（首启门禁与设置页「关于与隐私」共用）
 */
@Composable
fun LegalDocumentDialog(
    docType: LegalDocType,
    onDismiss: () -> Unit
) {
    val semantic = KitchenTheme.colors
    val contentText = remember(docType) {
        when (docType) {
            LegalDocType.PRIVACY -> PRIVACY_POLICY_FULL_TEXT
            LegalDocType.TERMS -> USER_TERMS_FULL_TEXT
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = semantic.warmOrange
            )
        },
        title = {
            Text(
                text = "大饼鲜厨记${docType.title}",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = contentText,
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = semantic.warmOrange)
            ) {
                Text("我已阅读")
            }
        }
    )
}

/**
 * 动态权限申请前的同步用途告知弹窗（严格符合小米应用商店权限透明规范）
 */
@Composable
fun PermissionRationaleDialog(
    icon: ImageVector,
    title: String,
    purpose: String,
    confirmLabel: String = "继续授权",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val semantic = KitchenTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(semantic.warmOrange.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = semantic.warmOrange, modifier = Modifier.size(24.dp))
            }
        },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Text(
                text = purpose,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = semantic.warmOrange)
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("暂不开启")
            }
        }
    )
}

object KitchenPermissionRationales {
    val notificationIcon: ImageVector get() = Icons.Rounded.NotificationsActive
    const val NOTIFICATION_TITLE = "开启通知权限"
    const val NOTIFICATION_PURPOSE =
        "用于在你启动厨房倒计时或开启每日做菜提醒时，在系统通知栏和焦点通知中显示倒计时进度与到点响铃提醒。若暂不开启，你仍可在应用内正常使用所有库存与菜谱功能。"

    val cameraIcon: ImageVector get() = Icons.Rounded.CameraAlt
    const val CAMERA_TITLE = "开启相机权限"
    const val CAMERA_PURPOSE =
        "仅用于拍摄食材进行本机离线识菜入库，或为你的菜谱与蔬菜保存本地实拍封面。照片默认仅保存在你的手机本地，绝不私自上传；拒绝后仍可使用相册选图或词库搜索。"
}

private const val PRIVACY_POLICY_FULL_TEXT = """生效与更新日期：2026 年 12 月 15 日

欢迎使用「大饼鲜厨记」（以下简称“本应用”）。我们非常重视您的个人隐私与数据安全，特制定本隐私政策，向您清晰说明我们如何处理与保护您的数据。

一、我们如何收集与使用信息
1. 本地优先架构：本应用无需注册登录。您录入的冰箱库存、食材保质期、自建菜谱、实拍照片、买菜清单与烹饪历史记录均默认仅存储在您的设备本地私有目录中，开发者不会收集、上传或备份您的上述数据。
2. 零设备标识追踪：本应用不接入广告 SDK，不收集 IMEI、OAID、位置信息、通讯录、短信、通话记录等敏感个人数据，不进行跨应用行为追踪。
3. 免费本机离线识图：当您使用「拍照识菜」功能且未配置第三方 AI 接口时，图像识别完全在您手机本地离线运行，照片不会发送至任何外部服务器。
4. 可选自定义 AI 扩展：仅当您主动在「设置 → 识菜与 AI 助手」中填写您自行申请的 OpenAI 兼容接口地址与 API Key，并主动触发拍照识菜或 AI 查菜谱时，本应用才会通过加密 HTTPS 将当前照片或菜名发送至您所指定的接口服务商以获取识别结果。您的 API Key 仅保存于本机，绝不会发送给本应用开发者。

二、系统权限申请与用途说明
本应用遵循“最小必要、按需申请”原则，仅在您使用对应功能时向系统申请授权：
• 相机权限（CAMERA）：用于拍摄蔬菜食材进行识菜入库或保存实拍图。拒绝授权后，您仍可使用相册选图与 153 种食材离线词库录入。
• 通知权限（POST_NOTIFICATIONS）：用于厨房多路倒计时到点提醒、焦点通知倒计时展示与您手动开启的每日做菜提醒。拒绝授权不影响其他功能。
• 网络访问权限（INTERNET / ACCESS_NETWORK_STATE）：仅在您主动配置并调用自定义 AI 接口时使用；未配置时应用全程离线运行。

三、您对数据的控制权
您随时可以在「设置 → 记录与数据」中：
• 一键导出脱敏 JSON 备份（自动隐藏本机 API Key）；
• 清空全部菜谱与冰箱库存，或恢复体验示例数据；
• 在手机系统设置中随时撤回相机或通知权限，或直接卸载应用以彻底清除全部本地数据。

四、未成年人保护
本应用面向家庭日常烹饪场景，不含账号社交或付费内容。若未成年人在使用过程中需要指导，建议在监护人陪同下阅读本政策。

五、联系与反馈
如您对本隐私政策或数据保护有任何疑问，可通过小米应用商店应用详情页的开发者联系方式与我们取得联系。"""

private const val USER_TERMS_FULL_TEXT = """更新日期：2026 年 12 月 15 日

感谢您使用「大饼鲜厨记」。请在使用前仔细阅读以下用户协议：

一、服务内容
「大饼鲜厨记」是一款面向日常家庭厨房的食材保鲜管理、冰箱库存追踪、菜谱管理、买菜清单与厨房多路计时工具，默认离线本地运行。

二、保鲜期与菜谱参考免责说明
1. 应用内置的 153 种食材冷藏参考天数与储存贴士综合常见食品安全指南整理，仅供参考。实际保鲜时长受冰箱温度、食材初始新鲜度及保存方式影响，请在食用前结合实物气味与外观自行判断。
2. 烹饪过程请务必注意用火、用电、用气与刀具安全，确保食材充分煮熟后再食用。
3. 若您自行配置第三方 AI 接口用于识菜或生成菜谱，其输出内容由您所选的第三方模型生成，请结合常识核对配料与火候。

三、知识产权
本应用界面设计、原创插画与骨骼动画代码归开发者所有，仅供个人非商业日常使用；您自行录入的菜谱文字与实拍照片版权归您本人所有。

四、协议变更
我们可能随版本迭代优化本协议与隐私政策，更新后将在应用内「设置 → 关于与隐私」中公示。"""
