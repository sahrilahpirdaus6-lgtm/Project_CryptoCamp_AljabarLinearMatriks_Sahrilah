package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("CryptoCam", appName)
  }

  @Test
  fun `test determinant calculation`() {
    val matrix = arrayOf(
      intArrayOf(3, 3),
      intArrayOf(2, 5)
    )
    val det = HillCipherProcessor.calculateDeterminant2x2(matrix)
    assertEquals(9, det)
  }

  @Test
  fun `test greatest common divisor`() {
    assertEquals(1, HillCipherProcessor.calculateGcd(9, 256))
    assertEquals(2, HillCipherProcessor.calculateGcd(6, 8))
    assertEquals(256, HillCipherProcessor.calculateGcd(0, 256))
  }

  @Test
  fun `test modular multiplicative inverse`() {
    val inverse = HillCipherProcessor.modularInverse(9, 256)
    assertEquals(57, inverse)
    
    // 9 * 57 = 513 = 2 * 256 + 1 ≡ 1 mod 256
    assertEquals(1, (9 * 57) % 256)
  }

  @Test
  fun `test matrix inversion modulo 256`() {
    val matrix = arrayOf(
      intArrayOf(3, 3),
      intArrayOf(2, 5)
    )
    val inverse = HillCipherProcessor.invertMatrix2x2Mod256(matrix)
    assertNotNull(inverse)
    
    assertEquals(29, inverse!![0][0])
    assertEquals(85, inverse[0][1])
    assertEquals(142, inverse[1][0])
    assertEquals(171, inverse[1][1])
  }

  @Test
  fun `test singular matrix returns null inverse`() {
    val matrix = arrayOf(
      intArrayOf(2, 4),
      intArrayOf(4, 8)
    )
    val inverse = HillCipherProcessor.invertMatrix2x2Mod256(matrix)
    assertNull(inverse)
  }
}
