package com.ironlog.notebook.reminders

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ironlog.notebook.MainActivity
import com.ironlog.notebook.R
import com.ironlog.notebook.ui.theme.*
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class AlarmAlertActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        val typeName = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_TYPE) ?: ReminderType.GYM.name
        val type = runCatching { ReminderType.valueOf(typeName) }.getOrDefault(ReminderType.GYM)
        val timeText = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))

        setContent {
            IronLogTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BgBlack)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = SurfaceDark,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, AccentPrimary.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_ironlog_mark),
                                    contentDescription = "IronLog",
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "IRONLOG",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AccentPrimary
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(72.dp)
                                    .background(AccentPrimary.copy(alpha = 0.16f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = if (type == ReminderType.GYM) Icons.Outlined.FitnessCenter else Icons.Outlined.DirectionsWalk,
                                    contentDescription = null,
                                    tint = AccentPrimary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Outlined.Alarm, contentDescription = null, tint = AccentSteel, modifier = Modifier.size(16.dp))
                                Text(timeText, style = MaterialTheme.typography.labelMedium, color = AccentSteel)
                            }

                            Text(
                                text = type.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = type.defaultMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(6.dp))

                            Button(
                                onClick = {
                                    AlarmSoundPlayer.stop(this@AlarmAlertActivity)
                                    startActivity(
                                        Intent(this@AlarmAlertActivity, MainActivity::class.java).apply {
                                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                        }
                                    )
                                    finish()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Stop Alarm & Open IronLog", fontWeight = FontWeight.SemiBold)
                            }

                            OutlinedButton(
                                onClick = {
                                    AlarmSoundPlayer.stop(this@AlarmAlertActivity)
                                    finish()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                border = BorderStroke(1.dp, BorderSubtle),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Dismiss", color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}
