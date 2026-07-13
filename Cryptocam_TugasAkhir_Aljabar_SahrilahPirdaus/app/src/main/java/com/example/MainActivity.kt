package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import android.content.ContentValues
import android.os.Environment
import java.io.OutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MyApplicationTheme

/**
 * CryptoCam: Image Pixel Encryption using Hill Cipher Matrix
 * A highly interactive, educational Android Application designed for a
 * Linear Algebra Final Project.
 *
 * This app performs pixel-by-pixel grayscale image encryption using a 2x2 Hill Cipher.
 * All modular arithmetic, matrix determinant evaluations, greatest common divisors,
 * modular matrix inversions, and matrix-vector multiplications are implemented
 * strictly via user-defined functions with manual nested loops, satisfying
 * academic requirements of transparent mathematical reasoning.
 */
fun saveBitmapToStorage(context: android.content.Context, bitmap: Bitmap, filename: String): Uri? {
    val resolver = context.contentResolver
    val imageCollection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    } else {
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    }

    val contentValues = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "$filename.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/CryptoCam")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
    }

    val imageUri = resolver.insert(imageCollection, contentValues)
    if (imageUri != null) {
        try {
            val outputStream: OutputStream? = resolver.openOutputStream(imageUri)
            if (outputStream != null) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
                outputStream.close()
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(imageUri, contentValues, null, null)
            }
            return imageUri
        } catch (e: Exception) {
            resolver.delete(imageUri, null, null)
            e.printStackTrace()
        }
    }
    return null
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    CryptoCamScreen(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        }
    }
}

// ==========================================
// CORE MATH ENGINE (USER-DEFINED FUNCTIONS)
// ==========================================

object HillCipherProcessor {

    /**
     * Calculates the determinant of a 2x2 matrix.
     * Formula: det(K) = a*d - b*c
     */
    fun calculateDeterminant2x2(matrix: Array<IntArray>): Int {
        val a = matrix[0][0]
        val b = matrix[0][1]
        val c = matrix[1][0]
        val d = matrix[1][1]
        return a * d - b * c
    }

    /**
     * Finds the Greatest Common Divisor (GCD) using the Euclidean algorithm.
     * This is used to validate if the key matrix is invertible under modulo 256.
     * Two integers a and b are coprime (invertible modulo) iff gcd(a, b) == 1.
     */
    fun calculateGcd(a: Int, b: Int): Int {
        var x = Math.abs(a)
        var y = Math.abs(b)
        while (y != 0) {
            val temp = y
            y = x % y
            x = temp
        }
        return x
    }

    /**
     * Computes the Modular Multiplicative Inverse of a number 'a' modulo 'm'
     * using the Extended Euclidean Algorithm.
     * Finds x such that (a * x) ≡ 1 (mod m).
     * Returns -1 if the modular inverse does not exist.
     */
    fun modularInverse(a: Int, m: Int): Int {
        val aMod = ((a % m) + m) % m
        var t = 0
        var newT = 1
        var r = m
        var newR = aMod
        
        while (newR != 0) {
            val quotient = r / newR
            val tempT = t
            t = newT
            newT = tempT - quotient * newT
            
            val tempR = r
            r = newR
            newR = tempR - quotient * newR
        }
        
        if (r > 1) return -1 // gcd(a, m) must be 1 for modular inverse to exist
        if (t < 0) t += m
        return t
    }

    /**
     * Finds the modular inverse of a 2x2 matrix under modulo 256.
     * Process:
     * 1. Calculate the determinant.
     * 2. Compute modular inverse of the determinant (det_inv) under mod 256.
     * 3. Construct the adjugate matrix: [[d, -b], [-c, a]].
     * 4. Multiply each element of the adjugate matrix by det_inv under modulo 256.
     * Returns null if the matrix is singular or has no modular inverse.
     */
    fun invertMatrix2x2Mod256(matrix: Array<IntArray>): Array<IntArray>? {
        val det = calculateDeterminant2x2(matrix)
        val m = 256
        val detMod = ((det % m) + m) % m
        
        // Validation: det must not be 0 and GCD(det, 256) must be 1
        if (detMod == 0 || calculateGcd(detMod, m) != 1) {
            return null
        }
        
        val detInv = modularInverse(detMod, m)
        if (detInv == -1) return null
        
        val a = matrix[0][0]
        val b = matrix[0][1]
        val c = matrix[1][0]
        val d = matrix[1][1]
        
        val inv = Array(2) { IntArray(2) }
        inv[0][0] = ((d * detInv) % m + m) % m
        inv[0][1] = (((-b) * detInv) % m + m) % m
        inv[1][0] = (((-c) * detInv) % m + m) % m
        inv[1][1] = ((a * detInv) % m + m) % m
        
        return inv
    }

    /**
     * Multiplies a 2x2 key matrix with a 2x1 pixel column vector under modulo 256.
     * Formula:
     * [Y1]   [k11  k12]   [X1]
     * [  ] = [        ] * [  ] (mod 256)
     * [Y2]   [k21  k22]   [X2]
     * Uses explicit, transparent nested loops.
     */
    fun multiplyMatrixVectorMod256(keyMatrix: Array<IntArray>, pixelVector: IntArray): IntArray {
        val result = IntArray(2)
        for (i in 0 until 2) {
            var sum = 0
            for (j in 0 until 2) {
                sum += keyMatrix[i][j] * pixelVector[j]
            }
            result[i] = ((sum % 256) + 256) % 256
        }
        return result
    }

    // ==========================================
    // IMAGE PROCESSING PIPELINE
    // ==========================================

    /**
     * Converts a standard colored Bitmap to an 8-bit Grayscale Bitmap data
     * containing a flat 1D array of 8-bit grayscale pixel values (0 to 255).
     */
    fun convertBitmapToGrayscaleArray(bitmap: Bitmap): GrayscaleData {
        val width = bitmap.width
        val height = bitmap.height
        val totalPixels = width * height
        
        val argbPixels = IntArray(totalPixels)
        bitmap.getPixels(argbPixels, 0, width, 0, 0, width, height)
        
        val grayPixels = IntArray(totalPixels)
        for (i in 0 until totalPixels) {
            val color = argbPixels[i]
            val r = (color shr 16) and 0xFF
            val g = (color shr 8) and 0xFF
            val b = color and 0xFF
            // Luminosity formula: 0.299R + 0.587G + 0.114B
            val gray = (0.299 * r + 0.587 * g + 0.114 * b).toInt()
            grayPixels[i] = gray.coerceIn(0, 255)
        }
        
        return GrayscaleData(grayPixels, width, height)
    }

    /**
     * Reconstructs an 8-bit Grayscale Bitmap from a flat 1D array of grayscale pixel values.
     */
    fun reconstructGrayscaleBitmap(grayPixels: IntArray, width: Int, height: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val totalPixels = width * height
        val argbPixels = IntArray(totalPixels)
        
        for (i in 0 until totalPixels) {
            val gray = if (i < grayPixels.size) grayPixels[i] else 0
            // Construct ARGB pixel: Alpha = 255, Red = Gray, Green = Gray, Blue = Gray
            argbPixels[i] = (0xFF shl 24) or (gray shl 16) or (gray shl 8) or gray
        }
        
        bitmap.setPixels(argbPixels, 0, width, 0, 0, width, height)
        return bitmap
    }

    /**
     * Encrypts the 1D grayscale pixel array using the Hill Cipher 2x2 key matrix.
     * Appends a padding of 0 if pixel count is odd.
     */
    fun encryptPixels(grayPixels: IntArray, keyMatrix: Array<IntArray>): IntArray {
        val size = grayPixels.size
        val paddedSize = if (size % 2 != 0) size + 1 else size
        val encrypted = IntArray(paddedSize)
        
        for (i in 0 until paddedSize step 2) {
            val p1 = if (i < size) grayPixels[i] else 0
            val p2 = if (i + 1 < size) grayPixels[i + 1] else 0
            
            val vector = intArrayOf(p1, p2)
            val cipherVector = multiplyMatrixVectorMod256(keyMatrix, vector)
            
            encrypted[i] = cipherVector[0]
            encrypted[i + 1] = cipherVector[1]
        }
        return encrypted
    }

    /**
     * Decrypts the 1D encrypted pixel array using the modular inverse key matrix.
     * Truncates back to original size.
     */
    fun decryptPixels(encryptedPixels: IntArray, invKeyMatrix: Array<IntArray>, originalSize: Int): IntArray {
        val size = encryptedPixels.size
        val decrypted = IntArray(originalSize)
        
        for (i in 0 until size step 2) {
            val c1 = encryptedPixels[i]
            val c2 = encryptedPixels[i + 1]
            
            val vector = intArrayOf(c1, c2)
            val plainVector = multiplyMatrixVectorMod256(invKeyMatrix, vector)
            
            if (i < originalSize) {
                decrypted[i] = plainVector[0]
            }
            if (i + 1 < originalSize) {
                decrypted[i + 1] = plainVector[1]
            }
        }
        return decrypted
    }
}

data class GrayscaleData(
    val pixels: IntArray,
    val width: Int,
    val height: Int
)

// ==========================================
// PROGRAMMATIC SAMPLE IMAGE GENERATORS
// ==========================================

fun generateSampleBitmap(patternType: String): Bitmap {
    val size = 256 // Stable resolution for real-time demo
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint()
    
    // Default white background
    paint.color = AndroidColor.WHITE
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
    
    when (patternType) {
        "Catur" -> { // Checkerboard
            val numBlocks = 8
            val blockSize = size / numBlocks
            for (r in 0 until numBlocks) {
                for (c in 0 until numBlocks) {
                    paint.color = if ((r + c) % 2 == 0) AndroidColor.DKGRAY else AndroidColor.LTGRAY
                    canvas.drawRect(
                        (c * blockSize).toFloat(),
                        (r * blockSize).toFloat(),
                        ((c + 1) * blockSize).toFloat(),
                        ((r + 1) * blockSize).toFloat(),
                        paint
                    )
                }
            }
        }
        "Geometris" -> { // Circle and cross pattern
            paint.color = AndroidColor.GRAY
            paint.strokeWidth = 2f
            for (i in 1..7) {
                val pos = (size / 8) * i
                canvas.drawLine(pos.toFloat(), 0f, pos.toFloat(), size.toFloat(), paint)
                canvas.drawLine(0f, pos.toFloat(), size.toFloat(), pos.toFloat(), paint)
            }
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 8f
            paint.color = AndroidColor.BLUE
            canvas.drawCircle((size / 2).toFloat(), (size / 2).toFloat(), (size / 4).toFloat(), paint)
            
            paint.color = AndroidColor.RED
            canvas.drawCircle((size / 2).toFloat(), (size / 2).toFloat(), (size / 3).toFloat(), paint)
            
            paint.color = AndroidColor.BLACK
            paint.strokeWidth = 4f
            canvas.drawLine(0f, (size / 2).toFloat(), size.toFloat(), (size / 2).toFloat(), paint)
            canvas.drawLine((size / 2).toFloat(), 0f, (size / 2).toFloat(), size.toFloat(), paint)
        }
        "Gradien" -> { // Grayscale gradient
            for (i in 0 until size) {
                val colorVal = (i * 255 / size)
                paint.color = AndroidColor.rgb(colorVal, colorVal, colorVal)
                canvas.drawLine(0f, i.toFloat(), size.toFloat(), i.toFloat(), paint)
            }
        }
        else -> { // Default logo
            paint.color = AndroidColor.BLACK
            paint.strokeWidth = 10f
            paint.style = Paint.Style.STROKE
            canvas.drawCircle((size / 2).toFloat(), (size / 2).toFloat(), (size / 3).toFloat(), paint)
            paint.style = Paint.Style.FILL
            paint.color = AndroidColor.DKGRAY
            canvas.drawRect(
                (size / 3).toFloat(), (size / 3).toFloat(),
                (size * 2 / 3).toFloat(), (size * 2 / 3).toFloat(), paint
            )
        }
    }
    return bitmap
}

fun resizeBitmapToMax(bitmap: Bitmap, maxSize: Int = 300): Bitmap {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= maxSize && height <= maxSize) return bitmap
    
    val aspectRatio = width.toFloat() / height.toFloat()
    val newWidth: Int
    val newHeight: Int
    if (aspectRatio > 1) {
        newWidth = maxSize
        newHeight = (maxSize / aspectRatio).toInt()
    } else {
        newHeight = maxSize
        newWidth = (maxSize * aspectRatio).toInt()
    }
    return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
}

// ==========================================
// COMPOSABLE UI SCREEN
// ==========================================

@Composable
fun CryptoCamScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    
    // Core images state
    var originalBitmapState by remember { mutableStateOf<Bitmap?>(generateSampleBitmap("Geometris")) }
    var grayscaleBitmapState by remember { 
        mutableStateOf<Bitmap?>(
            originalBitmapState?.let { HillCipherProcessor.convertBitmapToGrayscaleArray(it).let { data ->
                HillCipherProcessor.reconstructGrayscaleBitmap(data.pixels, data.width, data.height)
            }}
        ) 
    }
    var encryptedBitmapState by remember { mutableStateOf<Bitmap?>(null) }
    var decryptedBitmapState by remember { mutableStateOf<Bitmap?>(null) }
    
    // Extracted raw 1D arrays for theoretical operations
    var rawGrayscalePixels by remember { mutableStateOf<IntArray?>(null) }
    var encryptedPixels by remember { mutableStateOf<IntArray?>(null) }
    var decryptedPixels by remember { mutableStateOf<IntArray?>(null) }
    var imageWidth by remember { mutableStateOf(256) }
    var imageHeight by remember { mutableStateOf(256) }
    
    // Matrix inputs (k11, k12, k21, k22) - default to an invertible preset
    val keyInputs = remember { mutableStateListOf("3", "3", "2", "5") }
    
    // Math Validation variables
    var showMathErrorDialog by remember { mutableStateOf(false) }
    var mathErrorMessage by remember { mutableStateOf("") }
    
    // Processing / loading states
    var isEncrypting by remember { mutableStateOf(false) }
    var isDecrypting by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    
    // Status Console logs
    var consoleLogs by remember { 
        mutableStateOf(
            "=========================================\n" +
            "KONSOL LOG AKADEMIK CRYPTOCAM\n" +
            "Menunggu masukan matriks dan aksi...\n" +
            "========================================="
        )
    }

    // Initialize grayscale arrays from default sample on start
    LaunchedEffect(originalBitmapState) {
        originalBitmapState?.let { bmp ->
            val data = HillCipherProcessor.convertBitmapToGrayscaleArray(bmp)
            rawGrayscalePixels = data.pixels
            imageWidth = data.width
            imageHeight = data.height
            grayscaleBitmapState = HillCipherProcessor.reconstructGrayscaleBitmap(data.pixels, data.width, data.height)
            
            // Auto calculate verification for current key
            updateMathLogsAndVerify(keyInputs, onLogUpdated = { consoleLogs = it })
        }
    }

    // Picker for custom images
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val contentResolver = context.contentResolver
                val sourceBmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(contentResolver, uri)
                    ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(contentResolver, uri)
                }
                
                // Downscale for safe real-time computation
                val resized = resizeBitmapToMax(sourceBmp)
                originalBitmapState = resized
                encryptedBitmapState = null
                decryptedBitmapState = null
                encryptedPixels = null
                decryptedPixels = null
                
                Toast.makeText(context, "Gambar kustom berhasil dimuat!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal memuat gambar: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Dialog for mathematical validation failure
    if (showMathErrorDialog) {
        AlertDialog(
            onDismissRequest = { showMathErrorDialog = false },
            icon = { Icon(Icons.Filled.Error, contentDescription = "Error Matematika", tint = MaterialTheme.colorScheme.error) },
            title = { Text("Matriks Kunci Tidak Valid!", fontWeight = FontWeight.Bold) },
            text = { Text(mathErrorMessage) },
            confirmButton = {
                Button(onClick = { showMathErrorDialog = false }) {
                    Text("Paham, Ganti Kunci")
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF4F7F6)) // Gentle pastel blue/gray app background
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App Title Banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White) // Pure White Card Background
                .border(1.dp, Color(0xFFE0E2EC), RoundedCornerShape(24.dp))
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Science,
                    contentDescription = "CryptoCam Icon",
                    tint = Color(0xFF87A987), // Matches Sage Green accent
                    modifier = Modifier.size(32.dp)
                )
                Column {
                    Text(
                        text = "CryptoCam",
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Black,
                            fontSize = 24.sp,
                            color = Color(0xFF333333) // Deep Charcoal Gray
                        )
                    )
                    Text(
                        text = "Proyek Akhir Aljabar Linear - Enkripsi Gambar",
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = Color(0xFF666666) // Soft Charcoal Gray
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = Color(0xFFF4F7F6), // Soft pastel container
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Aplikasi Enkripsi & Dekripsi Piksel Menggunakan Hill Cipher Matrix (2x2)",
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontFamily = FontFamily.SansSerif,
                        color = Color(0xFF333333),
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(10.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        // CONTROL PANEL & INPUT KUNCI
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFE0E2EC)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Calculate, contentDescription = "Math Icon", tint = Color(0xFF87A987))
                    Text(
                        text = "INPUT MATRIKS KUNCI K (2x2)",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF333333), // Deep Charcoal
                        fontSize = 14.sp
                    )
                }

                Text(
                    text = "Masukkan nilai bilangan bulat (k11, k12, k21, k22). Matriks kunci harus memiliki nilai invers modulo 256.",
                    fontSize = 12.sp,
                    color = Color(0xFF666666) // Soft Charcoal
                )

                // 2x2 Input Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.width(200.dp)
                    ) {
                        // Row 1
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = keyInputs[0],
                                onValueChange = {
                                    keyInputs[0] = it
                                    updateMathLogsAndVerify(keyInputs, onLogUpdated = { logs -> consoleLogs = logs })
                                },
                                label = { Text("k11", color = Color(0xFF666666)) },
                                textStyle = TextStyle(color = Color(0xFF333333), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("k11_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF87A987),
                                    unfocusedBorderColor = Color(0xFFE0E2EC),
                                    focusedContainerColor = Color(0xFFF4F7F6),
                                    unfocusedContainerColor = Color(0xFFF4F7F6)
                                )
                            )
                            OutlinedTextField(
                                value = keyInputs[1],
                                onValueChange = {
                                    keyInputs[1] = it
                                    updateMathLogsAndVerify(keyInputs, onLogUpdated = { logs -> consoleLogs = logs })
                                },
                                label = { Text("k12", color = Color(0xFF666666)) },
                                textStyle = TextStyle(color = Color(0xFF333333), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("k12_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF87A987),
                                    unfocusedBorderColor = Color(0xFFE0E2EC),
                                    focusedContainerColor = Color(0xFFF4F7F6),
                                    unfocusedContainerColor = Color(0xFFF4F7F6)
                                )
                            )
                        }
                        // Row 2
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = keyInputs[2],
                                onValueChange = {
                                    keyInputs[2] = it
                                    updateMathLogsAndVerify(keyInputs, onLogUpdated = { logs -> consoleLogs = logs })
                                },
                                label = { Text("k21", color = Color(0xFF666666)) },
                                textStyle = TextStyle(color = Color(0xFF333333), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("k21_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF87A987),
                                    unfocusedBorderColor = Color(0xFFE0E2EC),
                                    focusedContainerColor = Color(0xFFF4F7F6),
                                    unfocusedContainerColor = Color(0xFFF4F7F6)
                                )
                            )
                            OutlinedTextField(
                                value = keyInputs[3],
                                onValueChange = {
                                    keyInputs[3] = it
                                    updateMathLogsAndVerify(keyInputs, onLogUpdated = { logs -> consoleLogs = logs })
                                },
                                label = { Text("k22", color = Color(0xFF666666)) },
                                textStyle = TextStyle(color = Color(0xFF333333), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("k22_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF87A987),
                                    unfocusedBorderColor = Color(0xFFE0E2EC),
                                    focusedContainerColor = Color(0xFFF4F7F6),
                                    unfocusedContainerColor = Color(0xFFF4F7F6)
                                )
                            )
                        }
                    }
                }

                // Preset Buttons
                Text(
                    text = "Preset Kunci Akademik:",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF333333),
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            keyInputs[0] = "3"; keyInputs[1] = "3"; keyInputs[2] = "2"; keyInputs[3] = "5"
                            updateMathLogsAndVerify(keyInputs, onLogUpdated = { consoleLogs = it })
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE0E2EC)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preset_1_button")
                    ) {
                        Text("Kunci Valid A", fontSize = 10.sp, color = Color(0xFF333333), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            keyInputs[0] = "5"; keyInputs[1] = "8"; keyInputs[2] = "17"; keyInputs[3] = "3"
                            updateMathLogsAndVerify(keyInputs, onLogUpdated = { consoleLogs = it })
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE0E2EC)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preset_2_button")
                    ) {
                        Text("Kunci Valid B", fontSize = 10.sp, color = Color(0xFF333333), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            keyInputs[0] = "2"; keyInputs[1] = "4"; keyInputs[2] = "4"; keyInputs[3] = "8"
                            updateMathLogsAndVerify(keyInputs, onLogUpdated = { consoleLogs = it })
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFCA5A5).copy(alpha = 0.4f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preset_invalid_button")
                    ) {
                        Text("Singular (Det=0)", fontSize = 10.sp, color = Color(0xFFB91C1C), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // IMAGE SELECTION AND PRESETS
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFE0E2EC)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Image, contentDescription = "Image Selector", tint = Color(0xFF87A987))
                    Text(
                        text = "PILIH GAMBAR CITRA DIGITAL",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF333333),
                        fontSize = 14.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { imagePickerLauncher.launch("image/*") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF87A987)), // Soft Sage Green
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("pilih_gambar_button")
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = "Gallery Icon", modifier = Modifier.size(16.dp), tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pilih dari Galeri", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }

                    Button(
                        onClick = {
                            originalBitmapState = generateSampleBitmap("Geometris")
                            encryptedBitmapState = null
                            decryptedBitmapState = null
                            encryptedPixels = null
                            decryptedPixels = null
                            Toast.makeText(context, "Gambar sampel dimuat!", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE0E2EC)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sample_grid_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reset Icon", modifier = Modifier.size(14.dp), tint = Color(0xFF333333))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset Sampel", fontSize = 11.sp, color = Color(0xFF333333), fontWeight = FontWeight.Bold)
                    }
                }

                // Extra programmatic patterns
                Text(
                    text = "Gunakan Pola Geometris Alternatif:",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF333333),
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = {
                            originalBitmapState = generateSampleBitmap("Catur")
                            encryptedBitmapState = null
                            decryptedBitmapState = null
                            encryptedPixels = null
                            decryptedPixels = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE0E2EC)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sample_checker_button")
                    ) {
                        Text("Papan Catur", fontSize = 10.sp, color = Color(0xFF333333), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            originalBitmapState = generateSampleBitmap("Gradien")
                            encryptedBitmapState = null
                            decryptedBitmapState = null
                            encryptedPixels = null
                            decryptedPixels = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE0E2EC)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sample_gradient_button")
                    ) {
                        Text("Gradien Linear", fontSize = 10.sp, color = Color(0xFF333333), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // ACTION BUTTONS (ENCRYPT / DECRYPT)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    val k11 = keyInputs[0].toIntOrNull()
                    val k12 = keyInputs[1].toIntOrNull()
                    val k21 = keyInputs[2].toIntOrNull()
                    val k22 = keyInputs[3].toIntOrNull()
                    
                    if (k11 == null || k12 == null || k21 == null || k22 == null) {
                        Toast.makeText(context, "Input matriks harus berupa bilangan bulat!", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    
                    val matrix = arrayOf(
                        intArrayOf(k11, k12),
                        intArrayOf(k21, k22)
                    )
                    
                    val det = HillCipherProcessor.calculateDeterminant2x2(matrix)
                    val detMod = ((det % 256) + 256) % 256
                    val gcd = HillCipherProcessor.calculateGcd(detMod, 256)
                    
                    if (detMod == 0 || gcd != 1) {
                        mathErrorMessage = "Waduh, matriks kunci tidak valid karena tidak memiliki invers dalam modulo 256. Yuk, coba masukkan kombinasi angka lain! 😊"
                        showMathErrorDialog = true
                        
                        consoleLogs = "=========================================\n" +
                                "ERROR VALIDASI MATRIKS\n" +
                                "=========================================\n" +
                                "Matriks kunci K tidak invertible mod 256!\n" +
                                "Proses Enkripsi DIBATALKAN.\n" +
                                "Sebab: GCD($detMod, 256) = $gcd (tidak koprima)."
                        return@Button
                    }
                    
                    // Run Encryption
                    originalBitmapState?.let { bmp ->
                        coroutineScope.launch {
                            isEncrypting = true
                            
                            // Let recomposition happen so the state is immediately updated
                            kotlinx.coroutines.yield()
                            
                            val data = HillCipherProcessor.convertBitmapToGrayscaleArray(bmp)
                            rawGrayscalePixels = data.pixels
                            imageWidth = data.width
                            imageHeight = data.height
                            
                            val startTime = System.currentTimeMillis()
                            val encrypted = withContext(Dispatchers.Default) {
                                HillCipherProcessor.encryptPixels(data.pixels, matrix)
                            }
                            val elapsed = System.currentTimeMillis() - startTime
                            
                            encryptedPixels = encrypted
                            encryptedBitmapState = HillCipherProcessor.reconstructGrayscaleBitmap(encrypted, data.width, data.height)
                            // Reset decryptions
                            decryptedBitmapState = null
                            decryptedPixels = null
                            
                            // Log math success
                            consoleLogs = formatAcademicSuccessLogs(matrix, encrypted.size, elapsed, true, null)
                            isEncrypting = false
                            Toast.makeText(context, "Enkripsi berhasil!", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF87A987)), // Soft Sage Green
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("jalankan_enkripsi_button")
            ) {
                Icon(Icons.Filled.Lock, contentDescription = "Encrypt Icon", tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Enkripsi Gambar", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
            }

            Button(
                onClick = {
                    val k11 = keyInputs[0].toIntOrNull()
                    val k12 = keyInputs[1].toIntOrNull()
                    val k21 = keyInputs[2].toIntOrNull()
                    val k22 = keyInputs[3].toIntOrNull()
                    
                    if (k11 == null || k12 == null || k21 == null || k22 == null) {
                        Toast.makeText(context, "Input matriks harus berupa bilangan bulat!", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    
                    val matrix = arrayOf(
                        intArrayOf(k11, k12),
                        intArrayOf(k21, k22)
                    )
                    
                    val invMatrix = HillCipherProcessor.invertMatrix2x2Mod256(matrix)
                    if (invMatrix == null) {
                        mathErrorMessage = "Waduh, matriks kunci tidak valid karena tidak memiliki invers dalam modulo 256. Yuk, coba masukkan kombinasi angka lain! 😊"
                        showMathErrorDialog = true
                        return@Button
                    }
                    
                    val currentEncrypted = encryptedPixels
                    if (currentEncrypted == null) {
                        Toast.makeText(context, "Silakan jalankan ENKRIPSI terlebih dahulu!", Toast.LENGTH_LONG).show()
                        consoleLogs = "=========================================\n" +
                                "PERINGATAN OPERASI DEKRIPSI\n" +
                                "=========================================\n" +
                                "Gagal: Data piksel terenkripsi tidak ditemukan.\n" +
                                "Anda harus menjalankan Enkripsi terlebih dahulu sebelum melakukan Dekripsi."
                        return@Button
                    }
                    
                    coroutineScope.launch {
                        isDecrypting = true
                        
                        // Let recomposition happen so the state is immediately updated
                        kotlinx.coroutines.yield()
                        
                        val originalSize = rawGrayscalePixels?.size ?: currentEncrypted.size
                        
                        val startTime = System.currentTimeMillis()
                        val decrypted = withContext(Dispatchers.Default) {
                            HillCipherProcessor.decryptPixels(currentEncrypted, invMatrix, originalSize)
                        }
                        val elapsed = System.currentTimeMillis() - startTime
                        
                        decryptedPixels = decrypted
                        decryptedBitmapState = HillCipherProcessor.reconstructGrayscaleBitmap(decrypted, imageWidth, imageHeight)
                        
                        // Update academic log
                        consoleLogs = formatAcademicSuccessLogs(matrix, decrypted.size, elapsed, false, invMatrix)
                        isDecrypting = false
                        Toast.makeText(context, "Dekripsi berhasil!", Toast.LENGTH_SHORT).show()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA0B2C6)), // Soft Muted Blue
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("jalankan_dekripsi_button")
            ) {
                Icon(Icons.Filled.LockOpen, contentDescription = "Decrypt Icon", tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Dekripsi Gambar", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
            }
        }

        // REAL-TIME VISUALIZATION PANEL
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFE0E2EC)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Science, contentDescription = "Visual", tint = Color(0xFF87A987))
                    Text(
                        text = "ALUR TRANSFORMASI CITRA PIKSEL",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF333333),
                        fontSize = 14.sp
                    )
                }

                // Horizontal Row of 3 Previews (Adaptive & Responsive Design)
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isWide = maxWidth >= 600.dp
                    
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            // Column 1: Gambar Asli
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Gambar Asli\n(Grayscale)",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF333333),
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.height(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(240.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(1.dp, Color(0xFFE0E2EC), RoundedCornerShape(16.dp))
                                        .background(Color(0xFFF1F0F4)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    grayscaleBitmapState?.let {
                                        Image(
                                            bitmap = it.asImageBitmap(),
                                            contentDescription = "Original Grayscale",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } ?: Text("Belum ada gambar", color = Color(0xFF999999), fontSize = 11.sp, textAlign = TextAlign.Center)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (grayscaleBitmapState != null) "${imageWidth}x${imageHeight}" else "-",
                                    fontSize = 11.sp,
                                    color = Color(0xFF666666),
                                    fontWeight = FontWeight.Normal
                                )
                                Spacer(modifier = Modifier.height(60.dp)) // Placeholder spacer so layout height matches columns with buttons
                            }
                            
                            // Arrow 1
                            Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Selanjutnya",
                                    tint = Color(0xFFA0B2C6),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            
                            // Column 2: Hasil Enkripsi
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Hasil Enkripsi\n(Noise)",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF333333),
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.height(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(240.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(1.dp, Color(0xFFE0E2EC), RoundedCornerShape(16.dp))
                                        .background(Color(0xFFF1F0F4)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    encryptedBitmapState?.let {
                                        Image(
                                            bitmap = it.asImageBitmap(),
                                            contentDescription = "Encrypted Image",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } ?: Text("Belum ada gambar", color = Color(0xFF999999), fontSize = 11.sp, textAlign = TextAlign.Center)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (isEncrypting) {
                                        "Sedang memproses... Mohon tunggu sebentar ya!"
                                    } else if (encryptedBitmapState != null) {
                                        "Terenkripsi"
                                    } else {
                                        "Menunggu"
                                    },
                                    fontSize = 11.sp,
                                    color = if (encryptedBitmapState != null && !isEncrypting) Color(0xFF87A987) else Color(0xFF666666),
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                ProminentDownloadButton(
                                    text = "💾 Simpan Hasil Enkripsi",
                                    enabled = encryptedBitmapState != null,
                                    baseColor = Color(0xFFA3B899),
                                    hoverColor = Color(0xFF87A987),
                                    testTag = "simpan_hasil_enkripsi_button"
                                ) {
                                    encryptedBitmapState?.let { bmp ->
                                        val uri = saveBitmapToStorage(context, bmp, "encrypted_image_${System.currentTimeMillis()}")
                                        if (uri != null) {
                                            Toast.makeText(context, "💾 Hasil Enkripsi berhasil disimpan ke Galeri/Pictures!", Toast.LENGTH_LONG).show()
                                        } else {
                                            Toast.makeText(context, "Gagal menyimpan gambar", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }
                            
                            // Arrow 2
                            Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Selanjutnya",
                                    tint = Color(0xFFA0B2C6),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            
                            // Column 3: Hasil Dekripsi
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Hasil Dekripsi\n",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF333333),
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.height(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(240.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(1.dp, Color(0xFFE0E2EC), RoundedCornerShape(16.dp))
                                        .background(Color(0xFFF1F0F4)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    decryptedBitmapState?.let {
                                        Image(
                                            bitmap = it.asImageBitmap(),
                                            contentDescription = "Decrypted Image",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } ?: Text("Belum ada gambar", color = Color(0xFF999999), fontSize = 11.sp, textAlign = TextAlign.Center)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (isDecrypting) {
                                        "Sedang memproses... Mohon tunggu sebentar ya!"
                                    } else if (decryptedBitmapState != null) {
                                        "Selesai"
                                    } else {
                                        "Menunggu"
                                    },
                                    fontSize = 11.sp,
                                    color = if (decryptedBitmapState != null && !isDecrypting) Color(0xFFA0B2C6) else Color(0xFF666666),
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                ProminentDownloadButton(
                                    text = "💾 Simpan Hasil Dekripsi",
                                    enabled = decryptedBitmapState != null,
                                    baseColor = Color(0xFF9BBEC8),
                                    hoverColor = Color(0xFF7CA7B5),
                                    testTag = "simpan_hasil_dekripsi_button"
                                ) {
                                    decryptedBitmapState?.let { bmp ->
                                        val uri = saveBitmapToStorage(context, bmp, "decrypted_image_${System.currentTimeMillis()}")
                                        if (uri != null) {
                                            Toast.makeText(context, "💾 Hasil Dekripsi berhasil disimpan ke Galeri/Pictures!", Toast.LENGTH_LONG).show()
                                        } else {
                                            Toast.makeText(context, "Gagal menyimpan gambar", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Compact mobile layout: Stacked beautiful centered columns
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Column 1: Gambar Asli
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Gambar Asli (Grayscale)",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF333333),
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(240.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(1.dp, Color(0xFFE0E2EC), RoundedCornerShape(16.dp))
                                        .background(Color(0xFFF1F0F4)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    grayscaleBitmapState?.let {
                                        Image(
                                            bitmap = it.asImageBitmap(),
                                            contentDescription = "Original Grayscale",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } ?: Text("Belum ada gambar", color = Color(0xFF999999), fontSize = 11.sp, textAlign = TextAlign.Center)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (grayscaleBitmapState != null) "${imageWidth}x${imageHeight}" else "-",
                                    fontSize = 11.sp,
                                    color = Color(0xFF666666),
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            
                            // Arrow 1
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Selanjutnya",
                                tint = Color(0xFFA0B2C6),
                                modifier = Modifier
                                    .size(24.dp)
                                    .rotate(90f)
                            )
                            
                            // Column 2: Hasil Enkripsi
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Hasil Enkripsi (Noise)",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF333333),
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(240.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(1.dp, Color(0xFFE0E2EC), RoundedCornerShape(16.dp))
                                        .background(Color(0xFFF1F0F4)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    encryptedBitmapState?.let {
                                        Image(
                                            bitmap = it.asImageBitmap(),
                                            contentDescription = "Encrypted Image",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } ?: Text("Belum ada gambar", color = Color(0xFF999999), fontSize = 11.sp, textAlign = TextAlign.Center)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (isEncrypting) {
                                        "Sedang memproses... Mohon tunggu sebentar ya!"
                                    } else if (encryptedBitmapState != null) {
                                        "Terenkripsi"
                                    } else {
                                        "Menunggu"
                                    },
                                    fontSize = 11.sp,
                                    color = if (encryptedBitmapState != null && !isEncrypting) Color(0xFF87A987) else Color(0xFF666666),
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                ProminentDownloadButton(
                                    text = "💾 Simpan Hasil Enkripsi",
                                    enabled = encryptedBitmapState != null,
                                    baseColor = Color(0xFFA3B899),
                                    hoverColor = Color(0xFF87A987),
                                    testTag = "simpan_hasil_enkripsi_button"
                                ) {
                                    encryptedBitmapState?.let { bmp ->
                                        val uri = saveBitmapToStorage(context, bmp, "encrypted_image_${System.currentTimeMillis()}")
                                        if (uri != null) {
                                            Toast.makeText(context, "💾 Hasil Enkripsi berhasil disimpan ke Galeri/Pictures!", Toast.LENGTH_LONG).show()
                                        } else {
                                            Toast.makeText(context, "Gagal menyimpan gambar", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }
                            
                            // Arrow 2
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Selanjutnya",
                                tint = Color(0xFFA0B2C6),
                                modifier = Modifier
                                    .size(24.dp)
                                    .rotate(90f)
                            )
                            
                            // Column 3: Hasil Dekripsi
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Hasil Dekripsi",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF333333),
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(240.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(1.dp, Color(0xFFE0E2EC), RoundedCornerShape(16.dp))
                                        .background(Color(0xFFF1F0F4)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    decryptedBitmapState?.let {
                                        Image(
                                            bitmap = it.asImageBitmap(),
                                            contentDescription = "Decrypted Image",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } ?: Text("Belum ada gambar", color = Color(0xFF999999), fontSize = 11.sp, textAlign = TextAlign.Center)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (isDecrypting) {
                                        "Sedang memproses... Mohon tunggu sebentar ya!"
                                    } else if (decryptedBitmapState != null) {
                                        "Selesai"
                                    } else {
                                        "Menunggu"
                                    },
                                    fontSize = 11.sp,
                                    color = if (decryptedBitmapState != null && !isDecrypting) Color(0xFFA0B2C6) else Color(0xFF666666),
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                ProminentDownloadButton(
                                    text = "💾 Simpan Hasil Dekripsi",
                                    enabled = decryptedBitmapState != null,
                                    baseColor = Color(0xFF9BBEC8),
                                    hoverColor = Color(0xFF7CA7B5),
                                    testTag = "simpan_hasil_dekripsi_button"
                                ) {
                                    decryptedBitmapState?.let { bmp ->
                                        val uri = saveBitmapToStorage(context, bmp, "decrypted_image_${System.currentTimeMillis()}")
                                        if (uri != null) {
                                            Toast.makeText(context, "💾 Hasil Dekripsi berhasil disimpan ke Galeri/Pictures!", Toast.LENGTH_LONG).show()
                                        } else {
                                            Toast.makeText(context, "Gagal menyimpan gambar", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // BOTTOM PANEL (KONSOL LOG & DETAILED MATHEMATICS)
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFE0E2EC)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("log_perhitungan_panel")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Code, contentDescription = "Code Logs", tint = Color(0xFF87A987))
                    Text(
                        text = "KONSOL LOG PERHITUNGAN MATEMATIKA",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF333333),
                        fontSize = 13.sp
                    )
                }

                Surface(
                    color = Color(0xFFF4F7F6), // Soft pastel blue/gray
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = consoleLogs,
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color(0xFF333333) // Deep Charcoal
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }
            }
        }
    }
}

/**
 * Validates current inputs and generates real-time logs about determinant, GCD, and inverse matrix.
 */
fun updateMathLogsAndVerify(keyInputs: List<String>, onLogUpdated: (String) -> Unit) {
    val k11 = keyInputs[0].toIntOrNull()
    val k12 = keyInputs[1].toIntOrNull()
    val k21 = keyInputs[2].toIntOrNull()
    val k22 = keyInputs[3].toIntOrNull()
    
    if (k11 == null || k12 == null || k21 == null || k22 == null) {
        onLogUpdated(
            "=========================================\n" +
            "ANALISIS TEORITIS KUNCI MATRIKS\n" +
            "=========================================\n" +
            "Status: [Menunggu masukan bilangan bulat]"
        )
        return
    }
    
    val matrix = arrayOf(
        intArrayOf(k11, k12),
        intArrayOf(k21, k22)
    )
    
    val det = HillCipherProcessor.calculateDeterminant2x2(matrix)
    val detMod = ((det % 256) + 256) % 256
    val gcd = HillCipherProcessor.calculateGcd(detMod, 256)
    val invMatrix = HillCipherProcessor.invertMatrix2x2Mod256(matrix)
    
    val statusStr = if (invMatrix != null) "VALID & INVERTIBLE (MOD 256)" else "TIDAK VALID (TIDAK MEMILIKI INVERS)"
    
    val sb = java.lang.StringBuilder()
    sb.append("=========================================\n")
    sb.append("ANALISIS TEORITIS MATRIKS KUNCI K\n")
    sb.append("=========================================\n")
    sb.append("Matriks Kunci K:\n")
    sb.append("  [ $k11   $k12 ]\n")
    sb.append("  [ $k21   $k22 ]\n\n")
    sb.append("1. Evaluasi Determinan:\n")
    sb.append("   det(K) = ($k11 * $k22) - ($k12 * $k21)\n")
    sb.append("          = ${k11 * k22} - ${k12 * k21} = $det\n")
    sb.append("   det(K) mod 256 = $detMod\n\n")
    sb.append("2. Syarat Invertibilitas Hill Cipher 256:\n")
    sb.append("   gcd(det(K) mod 256, 256) harus = 1\n")
    sb.append("   gcd($detMod, 256) = $gcd\n")
    sb.append("   Status Syarat: $statusStr\n\n")
    
    if (invMatrix != null) {
        val detInv = HillCipherProcessor.modularInverse(detMod, 256)
        sb.append("3. Perhitungan Matriks Invers K^-1 Mod 256:\n")
        sb.append("   Invers Determinan d^-1 = $detInv (karena $detMod * $detInv ≡ 1 mod 256)\n")
        sb.append("   Adjugate(K) = [  $k22  ${-k12} ]\n")
        sb.append("                 [ ${-k21}   $k11  ]\n")
        sb.append("   K^-1 = d^-1 * Adjugate(K) mod 256\n")
        sb.append("        = [ (${invMatrix[0][0]})   (${invMatrix[0][1]}) ]\n")
        sb.append("          [ (${invMatrix[1][0]})   (${invMatrix[1][1]}) ]\n")
    } else {
        sb.append("3. Perhitungan Matriks Invers K^-1 Mod 256:\n")
        sb.append("   Gagal: Matriks invers tidak dapat didefinisikan\n")
        sb.append("   karena det(K) tidak koprima dengan 256.")
    }
    
    onLogUpdated(sb.toString())
}

/**
 * Formats structured math calculation logs for display in the bottom academic console.
 */
fun formatAcademicSuccessLogs(
    matrix: Array<IntArray>,
    numPixelsProcessed: Int,
    timeMs: Long,
    isEncrypt: Boolean,
    invMatrix: Array<IntArray>?
): String {
    val sb = java.lang.StringBuilder()
    val label = if (isEncrypt) "ENKRIPSI CITRA (K * P mod 256)" else "DEKRIPSI CITRA (K^-1 * C mod 256)"
    sb.append("=========================================\n")
    sb.append("EKSEKUSI PIPELINE: $label\n")
    sb.append("=========================================\n")
    sb.append("Status: Berhasil dijalankan!\n")
    sb.append("Jumlah Piksel Terproses: $numPixelsProcessed\n")
    sb.append("Waktu Komputasi: $timeMs ms\n\n")
    
    if (isEncrypt) {
        sb.append("Rumus Enkripsi: C_i = (K * P_i) mod 256\n")
        sb.append("Matriks Transformasi K:\n")
        sb.append("  [ ${matrix[0][0]}   ${matrix[0][1]} ]\n")
        sb.append("  [ ${matrix[1][0]}   ${matrix[1][1]} ]\n\n")
        sb.append("Langkah Teknis:\n")
        sb.append("1. Konversi piksel RGB gambar ke Gray 8-bit [0-255].\n")
        sb.append("2. Pembuatan vektor kolom 2x1 dari sekuens piksel.\n")
        sb.append("3. Kalikan matriks dengan setiap sekuens vektor mod 256.\n")
        sb.append("4. Rekonstruksi data piksel teracak menjadi visual noise.")
    } else {
        sb.append("Rumus Dekripsi: P_i = (K^-1 * C_i) mod 256\n")
        if (invMatrix != null) {
            sb.append("Matriks Invers Pemulihan K^-1:\n")
            sb.append("  [ ${invMatrix[0][0]}   ${invMatrix[0][1]} ]\n")
            sb.append("  [ ${invMatrix[1][0]}   ${invMatrix[1][1]} ]\n\n")
        }
        sb.append("Langkah Teknis:\n")
        sb.append("1. Ambil data piksel terenkripsi.\n")
        sb.append("2. Pembuatan sekuens vektor acak 2x1.\n")
        sb.append("3. Kalikan matriks invers K^-1 dengan setiap vektor acak mod 256.\n")
        sb.append("4. Pemulihan piksel asli dan rekonstruksi visual sempurna.")
    }
    
    return sb.toString()
}

@Composable
fun ProminentDownloadButton(
    text: String,
    enabled: Boolean,
    baseColor: Color,
    hoverColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    
    // Choose colors based on state
    val containerColor = if (!enabled) {
        Color(0xFFF1F0F4)
    } else if (isHovered) {
        hoverColor
    } else {
        baseColor
    }
    
    val contentColor = if (!enabled) {
        Color(0xFF999999)
    } else {
        Color.White // Crisp white text for modern look
    }
    
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = Color(0xFFF1F0F4),
            disabledContentColor = Color(0xFF999999)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = if (enabled) 4.dp else 0.dp,
            pressedElevation = if (enabled) 8.dp else 0.dp,
            focusedElevation = if (enabled) 6.dp else 0.dp,
            hoveredElevation = if (enabled) 6.dp else 0.dp
        ),
        interactionSource = interactionSource,
        border = BorderStroke(1.dp, if (enabled) containerColor.copy(alpha = 0.8f) else Color.Transparent),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), // modern bold height padding
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp) // satisfying prominent height
            .testTag(testTag)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor
        )
    }
}

