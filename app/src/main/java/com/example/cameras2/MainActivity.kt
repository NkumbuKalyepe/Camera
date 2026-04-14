package com.example.cameras2

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.icu.text.SimpleDateFormat
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.util.Base64
import android.widget.Button
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.cameras2.databinding.ActivityMainBinding
import com.google.firebase.database.FirebaseDatabase
import java.io.ByteArrayOutputStream
import java.util.Date
import java.util.Locale


class MainActivity : AppCompatActivity() {
private lateinit var binding: ActivityMainBinding
    private val database= FirebaseDatabase.getInstance()
        .getReference("photos")
   private var  capturedBitmap: Bitmap?=null
    private val cameraLauncher=registerForActivityResult(ActivityResultContracts.
    StartActivityForResult()){
        result -> if(result.resultCode==RESULT_OK){
            val bitmap= result.data?.extras?.get("data") as? Bitmap
        if(bitmap!=null){
            capturedBitmap=bitmap
            showPhoto(bitmap)
        }
        else{
            Toast.makeText(this, "Failed to capture photo",
                Toast.LENGTH_LONG).show()
        }
        }

    }
    private val permissionLauncher=registerForActivityResult(ActivityResultContracts.RequestPermission())
    {granted ->

        if(granted){
            launchCamera()
        }
        else{
            Toast.makeText(this,
                "Camera permission is required to take photos",
                Toast.LENGTH_LONG).show()
        }
    }

    private fun showPhoto(bitmap: Bitmap) {
        binding.ivPhoto.setImageBitmap(bitmap)
        binding.ivPhoto.visibility= View.VISIBLE
        binding.tvPlaceholder.visibility= View.GONE
        binding.btnUploadPhoto.isEnabled=true
        binding.tvStatus.text= getString(R.string.successful)


    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding= ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.btnTakePhoto.setOnClickListener {

            checkCameraPermissions()
        }
        binding.btnUploadPhoto.setOnClickListener {
            uploadToFirebase()

        }
    }

    private fun uploadToFirebase() {
        val bitmap=capturedBitmap?:run{
            Toast.makeText(this, "No photo to upload", Toast.LENGTH_LONG).show()
            return
        }
        binding.progressBar.visibility= View.VISIBLE
        binding.btnUploadPhoto.isEnabled=true
        binding.btnTakePhoto.isEnabled= false

        //lets convert the bitmap to base64
        val base64Image=bitmapToBase64(bitmap)
        val timestamp= System.currentTimeMillis()
        val date= SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(timestamp))
        val photoData= mapOf("imageBase64" to base64Image, "timestamp" to timestamp, "date" to date, "description" to "Photo Captured")
        database.push().setValue(photoData).addOnSuccessListener{
            binding.progressBar.visibility= View.GONE
            binding.btnTakePhoto.isEnabled= true
            binding.tvStatus.text="upload on $date"
            binding.tvStatus.visibility= View.VISIBLE
        }.addOnFailureListener{
            binding.progressBar.visibility=View.GONE
            binding.btnTakePhoto.isEnabled=true
            binding.btnUploadPhoto.isEnabled=true
            Toast.makeText(this, "Upload Failed", Toast.LENGTH_LONG).show()
        }

    }

    private fun bitmapToBase64(bitmap: Bitmap): String
    {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
        val byteArray=out.toByteArray()
        return android.util.Base64.encodeToString(byteArray, Base64.DEFAULT)
    }

    private fun checkCameraPermissions() {
        when{
            ContextCompat.checkSelfPermission(this,
                android.Manifest.permission.CAMERA)== PackageManager.PERMISSION_GRANTED->
            {
                launchCamera()
            }

            ActivityCompat.shouldShowRequestPermissionRationale(
            this, Manifest.permission.CAMERA) -> {

            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
            else -> {

                permissionLauncher.launch(Manifest.permission.CAMERA)

            } } }

    private fun launchCamera() {
        val cameraIntent= Intent(MediaStore.ACTION_IMAGE_CAPTURE)

        if(cameraIntent.resolveActivity(packageManager)!=null)
        {
            cameraLauncher.launch(cameraIntent)
        }
        else
        {
            Toast.makeText(this@MainActivity, "Camera app not found on device",
                Toast.LENGTH_LONG).show()

        }
    }

}