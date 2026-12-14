package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.ui.theme.*
import java.io.File

@Composable
fun InAppCameraDialog(
  title: String,
  filePrefix: String = "photo",
  onDismiss: () -> Unit,
  onPhotoCaptured: (Uri) -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED,
    )
  }
  var permissionDeniedOnce by remember { mutableStateOf(false) }

  var capturedUriString by rememberSaveable { mutableStateOf<String?>(null) }
  var pendingSystemUriString by rememberSaveable { mutableStateOf<String?>(null) }
  var useFrontCamera by remember { mutableStateOf(false) }
  var hasBackCamera by remember { mutableStateOf(true) }
  var hasFrontCamera by remember { mutableStateOf(false) }
  var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_AUTO) }
  var isCapturing by remember { mutableStateOf(false) }
  var cameraError by remember { mutableStateOf<String?>(null) }
  var cameraReady by remember { mutableStateOf(false) }
  var retryTrigger by remember { mutableIntStateOf(0) }

  var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
  var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
  val previewView = remember {
    PreviewView(context).apply {
      layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
      )
      scaleType = PreviewView.ScaleType.FILL_CENTER
      implementationMode = PreviewView.ImplementationMode.COMPATIBLE
    }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasCameraPermission = granted
    if (!granted) permissionDeniedOnce = true
  }

  val systemCameraLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.TakePicture(),
  ) { ok ->
    val saved = pendingSystemUriString
    if (ok && !saved.isNullOrBlank()) {
      capturedUriString = saved
      cameraError = null
    } else if (!ok) {
      cameraError = "সিস্টেম ক্যামেরা থেকে ছবি পাওয়া যায়নি।"
    }
  }

  fun createTempPhotoFileAndUri(): Pair<File, Uri> {
    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
    val file = File(dir, "${filePrefix}_${System.currentTimeMillis()}.jpg")
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    return file to uri
  }

  fun launchSystemCameraFallback() {
    try {
      val (_, uri) = createTempPhotoFileAndUri()
      pendingSystemUriString = uri.toString()
      systemCameraLauncher.launch(uri)
    } catch (e: Exception) {
      cameraError = "ডিভাইসে কোনো সিস্টেম ক্যামেরা চালু করা যায়নি (${e.localizedMessage ?: "ত্রুটি"})।"
    }
  }

  LaunchedEffect(Unit) {
    if (!hasCameraPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  LaunchedEffect(hasCameraPermission, useFrontCamera, flashMode, retryTrigger) {
    if (!hasCameraPermission || capturedUriString != null) return@LaunchedEffect
    cameraReady = false
    cameraError = null

    val providerFuture = ProcessCameraProvider.getInstance(context)
    providerFuture.addListener(
      {
        try {
          val provider = providerFuture.get()
          cameraProviderRef = provider

          val backAvailable = runCatching { provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) }.getOrDefault(false)
          val frontAvailable = runCatching { provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) }.getOrDefault(false)
          hasBackCamera = backAvailable
          hasFrontCamera = frontAvailable

          val selector = when {
            !useFrontCamera && backAvailable -> CameraSelector.DEFAULT_BACK_CAMERA
            useFrontCamera && frontAvailable -> CameraSelector.DEFAULT_FRONT_CAMERA
            backAvailable -> CameraSelector.DEFAULT_BACK_CAMERA
            frontAvailable -> CameraSelector.DEFAULT_FRONT_CAMERA
            else -> {
              cameraError = "এই ডিভাইসে কোনো চালু ক্যামেরা পাওয়া যায়নি।"
              return@addListener
            }
          }

          val preview = Preview.Builder().build().also {
            it.surfaceProvider = previewView.surfaceProvider
          }
          val imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setFlashMode(flashMode)
            .build()

          provider.unbindAll()
          provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
          imageCaptureRef = imageCapture
          cameraReady = true
        } catch (e: Exception) {
          cameraError = "ক্যামেরা চালু করা যায়নি: ${e.localizedMessage ?: "অজানা ত্রুটি"}"
        }
      },
      ContextCompat.getMainExecutor(context),
    )
  }

  DisposableEffect(Unit) {
    onDispose {
      runCatching { cameraProviderRef?.unbindAll() }
    }
  }

  Dialog(
    onDismissRequest = {
      runCatching { cameraProviderRef?.unbindAll() }
      onDismiss()
    },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      color = Color(0xFF0F172A),
      modifier = Modifier.fillMaxSize().systemBarsPadding(),
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Top camera bar
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F172A))
            .padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = {
              runCatching { cameraProviderRef?.unbindAll() }
              onDismiss()
            },
            modifier = Modifier.testTag("camera_close_button"),
          ) {
            Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
          }
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (hasCameraPermission && capturedUriString == null) {
              IconButton(
                onClick = {
                  flashMode = when (flashMode) {
                    ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                    ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
                    else -> ImageCapture.FLASH_MODE_AUTO
                  }
                },
              ) {
                Icon(
                  imageVector = when (flashMode) {
                    ImageCapture.FLASH_MODE_ON -> Icons.Filled.FlashOn
                    ImageCapture.FLASH_MODE_OFF -> Icons.Filled.FlashOff
                    else -> Icons.Filled.FlashAuto
                  },
                  contentDescription = "ফ্ল্যাশ মোড",
                  tint = Color.White,
                )
              }
              if (hasBackCamera && hasFrontCamera) {
                IconButton(onClick = { useFrontCamera = !useFrontCamera }) {
                  Icon(Icons.Filled.Cameraswitch, contentDescription = "ক্যামেরা ঘোরান", tint = Color.White)
                }
              }
            } else {
              Spacer(modifier = Modifier.width(48.dp))
            }
          }
        }

        // Main viewport
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .background(Color.Black),
          contentAlignment = Alignment.Center,
        ) {
          val previewUri = capturedUriString?.let { Uri.parse(it) }
          when {
            previewUri != null -> {
              AsyncImage(
                model = previewUri,
                contentDescription = "তোলা ছবি",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
              )
            }
            !hasCameraPermission -> {
              CameraFallbackCard(
                icon = Icons.Filled.NoPhotography,
                heading = "ক্যামেরা অনুমতি প্রয়োজন",
                message = if (permissionDeniedOnce) {
                  "ক্যামেরা দিয়ে ছবি তুলতে অনুমতি দিন অথবা নিচের সিস্টেম ক্যামেরা ব্যবহার করুন।"
                } else {
                  "ছবি তুলতে অনুগ্রহ করে ক্যামেরা ব্যবহারের অনুমতি দিন।"
                },
                primaryLabel = "অনুমতি দিন",
                onPrimaryClick = {
                  if (permissionDeniedOnce) {
                    runCatching {
                      context.startActivity(
                        Intent(
                          Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                          Uri.fromParts("package", context.packageName, null),
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                      )
                    }.onFailure { permissionLauncher.launch(Manifest.permission.CAMERA) }
                  } else {
                    permissionLauncher.launch(Manifest.permission.CAMERA)
                  }
                },
                secondaryLabel = "সিস্টেম ক্যামেরা",
                onSecondaryClick = { launchSystemCameraFallback() },
              )
            }
            cameraError != null -> {
              CameraFallbackCard(
                icon = Icons.Filled.WarningAmber,
                heading = "ইন-অ্যাপ ক্যামেরা সমস্যা",
                message = cameraError ?: "ক্যামেরা চালু করা যায়নি।",
                primaryLabel = "আবার চেষ্টা করুন",
                onPrimaryClick = { retryTrigger++ },
                secondaryLabel = "সিস্টেম ক্যামেরা",
                onSecondaryClick = { launchSystemCameraFallback() },
              )
            }
            else -> {
              AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize(),
              )
              if (!cameraReady) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  CircularProgressIndicator(color = EmeraldPrimary)
                  Text("ক্যামেরা প্রস্তুত হচ্ছে...", color = Color.White, style = MaterialTheme.typography.bodySmall)
                }
              }
            }
          }
        }

        // Bottom Controls
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F172A))
            .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
          val previewUri = capturedUriString?.let { Uri.parse(it) }
          if (previewUri != null) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              OutlinedButton(
                onClick = {
                  capturedUriString = null
                  retryTrigger++
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                modifier = Modifier.weight(1f).height(48.dp).testTag("camera_retake_button"),
              ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("আবার তুলুন")
              }
              Button(
                onClick = {
                  runCatching { cameraProviderRef?.unbindAll() }
                  onPhotoCaptured(previewUri)
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.weight(1f).height(48.dp).testTag("camera_confirm_button"),
              ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("ছবি ব্যবহার করুন")
              }
            }
          } else if (hasCameraPermission && cameraError == null) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              TextButton(
                onClick = { launchSystemCameraFallback() },
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                modifier = Modifier.width(104.dp),
              ) {
                Text("সিস্টেম ক্যামেরা", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
              }

              // Shutter Button
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .size(72.dp)
                  .clip(CircleShape)
                  .border(4.dp, Color.White, CircleShape)
                  .padding(6.dp)
                  .clip(CircleShape)
                  .background(if (cameraReady && !isCapturing) EmeraldPrimary else SlateMuted)
                  .clickable(enabled = cameraReady && !isCapturing) {
                    val capture = imageCaptureRef ?: return@clickable
                    isCapturing = true
                    val (tempFile, finalUri) = createTempPhotoFileAndUri()
                    val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()
                    capture.takePicture(
                      outputOptions,
                      ContextCompat.getMainExecutor(context),
                      object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                          isCapturing = false
                          val savedUri = outputFileResults.savedUri ?: finalUri
                          capturedUriString = savedUri.toString()
                        }

                        override fun onError(exception: ImageCaptureException) {
                          isCapturing = false
                          cameraError = "ছবি তুলতে সমস্যা হয়েছে: ${exception.localizedMessage ?: "আবার চেষ্টা করুন"}"
                        }
                      },
                    )
                  }
                  .testTag("camera_shutter_button"),
              ) {
                if (isCapturing) {
                  CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(26.dp),
                  )
                } else {
                  Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = "ছবি তুলুন",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                  )
                }
              }

              Spacer(modifier = Modifier.width(104.dp))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CameraFallbackCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  heading: String,
  message: String,
  primaryLabel: String,
  onPrimaryClick: () -> Unit,
  secondaryLabel: String,
  onSecondaryClick: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = CardWhite),
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier.padding(24.dp).widthIn(max = 360.dp),
  ) {
    Column(
      modifier = Modifier.padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(icon, contentDescription = null, tint = AmberText, modifier = Modifier.size(40.dp))
      Text(heading, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SlateInk)
      Text(message, style = MaterialTheme.typography.bodySmall, color = SlateMuted, textAlign = TextAlign.Center)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = onSecondaryClick, modifier = Modifier.weight(1f)) {
          Text(secondaryLabel, style = MaterialTheme.typography.labelSmall)
        }
        Button(onClick = onPrimaryClick, modifier = Modifier.weight(1f)) {
          Text(primaryLabel, style = MaterialTheme.typography.labelSmall)
        }
      }
    }
  }
}
