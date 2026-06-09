package com.streamcam.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.pedro.common.ConnectChecker
import com.pedro.encoder.input.video.CameraHelper
import com.pedro.rtmp.utils.ConnectCheckerRtmp
import com.pedro.library.rtmp.RtmpCamera2
import com.streamcam.app.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity(), ConnectChecker {

    private lateinit var binding: ActivityMainBinding
    private lateinit var rtmpCamera: RtmpCamera2

    private var isStreaming = false
    private var isRecordingLocally = false

    companion object {
        private const val TAG = "StreamCam"
        private const val REQUEST_PERMISSIONS = 100
        private val REQUIRED_PERMISSIONS = arrayOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupCamera()
        setupButtons()
        checkPermissions()
    }

    private fun setupCamera() {
        rtmpCamera = RtmpCamera2(binding.surfaceView, this)
        rtmpCamera.setReTries(5)
    }

    private fun setupButtons() {
        binding.btnStream.setOnClickListener {
            if (!isStreaming) startStream() else stopStream()
        }

        binding.btnSwitchCamera.setOnClickListener {
            rtmpCamera.switchCamera()
        }

        binding.btnFlash.setOnClickListener {
            if (rtmpCamera.isLanternSupported) {
                rtmpCamera.enableLantern()
                binding.btnFlash.text = if (rtmpCamera.isLanternEnabled) "Flash ON" else "Flash OFF"
            } else {
                Toast.makeText(this, "Flash no soportado", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnPresetRtmp.setOnClickListener {
            binding.etStreamUrl.setText("rtmp://a.rtmp.youtube.com/live2/")
            binding.etStreamKey.hint = "Tu Stream Key de YouTube"
        }

        binding.btnPresetRtsp.setOnClickListener {
            binding.etStreamUrl.setText("rtsp://")
            binding.etStreamKey.hint = "Stream name"
        }
    }

    private fun startStream() {
        val url = binding.etStreamUrl.text.toString().trim()
        val key = binding.etStreamKey.text.toString().trim()

        if (url.isEmpty()) {
            showError("Ingresa la URL del servidor")
            return
        }

        val fullUrl = if (key.isNotEmpty()) "$url$key" else url

        if (!rtmpCamera.isStreaming) {
            val prepared = rtmpCamera.prepareAudio(
                128 * 1024,  // bitrate audio 128kbps
                44100,       // sample rate
                true         // stereo
            ) && rtmpCamera.prepareVideo(
                1280, 720,   // resolución HD
                30,          // fps
                4 * 1024 * 1024  // bitrate video 4Mbps
            )

            if (prepared) {
                rtmpCamera.startStream(fullUrl)
                binding.statusIndicator.visibility = View.VISIBLE
                binding.tvStatus.text = "Conectando..."
                binding.btnStream.text = "Detener"
                isStreaming = true
            } else {
                showError("Error al preparar cámara/micrófono")
            }
        }
    }

    private fun stopStream() {
        rtmpCamera.stopStream()
        binding.statusIndicator.visibility = View.INVISIBLE
        binding.tvStatus.text = "Detenido"
        binding.btnStream.text = "Iniciar Stream"
        isStreaming = false
    }

    // ConnectChecker callbacks
    override fun onConnectionStarted(url: String) {
        runOnUiThread { binding.tvStatus.text = "Conectando a servidor..." }
    }

    override fun onConnectionSuccess() {
        runOnUiThread {
            binding.tvStatus.text = "En vivo"
            binding.statusIndicator.setBackgroundResource(R.drawable.circle_red)
            Toast.makeText(this, "Stream iniciado", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onConnectionFailed(reason: String) {
        runOnUiThread {
            binding.tvStatus.text = "Error de conexion"
            binding.statusIndicator.setBackgroundResource(R.drawable.circle_gray)
            showError("Conexion fallida: $reason")
            if (rtmpCamera.shouldRetry(reason)) {
                rtmpCamera.reTry(1000, reason)
                binding.tvStatus.text = "Reintentando..."
            } else {
                stopStream()
            }
        }
    }

    override fun onNewBitrate(bitrate: Long) {
        runOnUiThread {
            binding.tvBitrate.text = "${bitrate / 1000} kbps"
        }
    }

    override fun onDisconnect() {
        runOnUiThread {
            binding.tvStatus.text = "Desconectado"
            binding.statusIndicator.setBackgroundResource(R.drawable.circle_gray)
        }
    }

    override fun onAuthError() {
        runOnUiThread { showError("Error de autenticacion") }
    }

    override fun onAuthSuccess() {
        runOnUiThread { Toast.makeText(this, "Autenticado", Toast.LENGTH_SHORT).show() }
    }

    private fun checkPermissions() {
        val missing = REQUIRED_PERMISSIONS.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), REQUEST_PERMISSIONS)
        } else {
            startCameraPreview()
        }
    }

    private fun startCameraPreview() {
        if (!rtmpCamera.isOnPreview) {
            rtmpCamera.startPreview(CameraHelper.Facing.BACK, 1280, 720)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_PERMISSIONS) {
            if (grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                startCameraPreview()
            } else {
                showError("Se necesitan permisos de camara y microfono")
            }
        }
    }

    override fun onPause() {
        super.onPause()
        if (rtmpCamera.isStreaming) rtmpCamera.stopStream()
        if (rtmpCamera.isOnPreview) rtmpCamera.stopPreview()
    }

    override fun onResume() {
        super.onResume()
        startCameraPreview()
    }

    private fun showError(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
        Log.e(TAG, msg)
    }
}
