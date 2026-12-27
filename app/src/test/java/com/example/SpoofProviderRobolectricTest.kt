package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.SpoofProfile
import com.example.data.SpoofRepository
import com.example.provider.SpoofPropContract
import com.example.provider.SpoofPropProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SpoofProviderRobolectricTest {

  @Test
  fun providerServesBaseMappingsUserOverridesAndProtectsFixedProfiles() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val controller = Robolectric.buildContentProvider(SpoofPropProvider::class.java)
      .create(SpoofPropContract.AUTHORITY)
    val provider = controller.get()
    val repo = SpoofRepository.getInstance(context)

    // Base [map] from games_spoof.prop starts active for pre-mapped games
    val initialBundle = provider.call(
      SpoofPropContract.METHOD_GET_PROPS_FOR_PACKAGE,
      "com.tencent.ig",
      null,
    )
    assertTrue(initialBundle.getBoolean("matched"))
    assertEquals("galaxyzfold5", initialBundle.getString("profile"))

    // Fixed system profiles cannot be deleted
    assertFalse(repo.deleteTemporaryProfile("galaxyzfold5"))

    // Temporary profiles can be created and assigned to pre-mapped apps
    assertTrue(
      repo.saveTemporaryProfile(
        SpoofProfile(
          id = "custom_test_device",
          displayName = "Custom Test",
          manufacturer = "TestOEM",
          model = "TEST-99",
        )
      )
    )

    repo.setAppMapping(
      packageName = "com.tencent.ig",
      appLabel = "PUBG Mobile",
      profileId = "custom_test_device",
    )

    val updatedBundle = provider.call(
      SpoofPropContract.METHOD_GET_PROPS_FOR_PACKAGE,
      "com.tencent.ig",
      null,
    )
    assertTrue(updatedBundle.getBoolean("matched"))
    assertEquals("custom_test_device", updatedBundle.getString("profile"))
    assertEquals("TEST-99", updatedBundle.getString("model"))

    // Explicitly unlinking a pre-mapped app suppresses the base [map] entry
    repo.setAppMapping("com.tencent.ig", null, null)
    val unlinkedBundle = provider.call(
      SpoofPropContract.METHOD_GET_PROPS_FOR_PACKAGE,
      "com.tencent.ig",
      null,
    )
    assertFalse(unlinkedBundle.getBoolean("matched"))

    // Cleanup temporary profile
    assertTrue(repo.deleteTemporaryProfile("custom_test_device"))
  }
}
