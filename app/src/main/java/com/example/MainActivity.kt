package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.download.DownloadEngine
import com.example.ui.DownloadManagerViewModel
import com.example.ui.shell.MiesDownloadManagerScreen

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    DownloadEngine.getInstance(applicationContext).registerActivity(this)
    enableEdgeToEdge()
    setContent {
      val vm: DownloadManagerViewModel = viewModel()
      MiesDownloadManagerScreen(viewModel = vm)
    }
  }

  override fun onStart() {
    super.onStart()
    DownloadEngine.getInstance(applicationContext).onActivityStarted(this)
  }

  override fun onDestroy() {
    DownloadEngine.getInstance(applicationContext).unregisterActivity(this)
    super.onDestroy()
  }
}
