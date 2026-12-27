package com.example

import com.example.data.PropSourceType
import com.example.data.SpoofPropParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class SpoofPropParserTest {

  @Test
  fun parseAndSerializeRoundTripPreservesProfilesAndMappings() {
    val sample = """
      # Galaxy Z Fold 5
      [profile.galaxyzfold5]
      manufacturer=samsung
      brand=samsung
      device=q5q
      model=SM-F9460
      name=q5qzs

      # Google Pixel 11 Pro XL
      [profile.google_pixel_11_pro_xl]
      manufacturer=Google
      brand=google
      device=kodiak
      model=Pixel 11 Pro XL
      name=kodiak
      build_id=CP4A.261105.040.D1
      incremental=16731845
      type=user
      tags=release-keys
      fingerprint=google/kodiak/kodiak:17/CP4A.261105.040.D1/16731845:user/release-keys
      security_patch=2026-11-05
      release=17

      [map]
      # PUBG Mobile (Global)
      com.tencent.ig=galaxyzfold5
      com.google.android.apps.photos=google_pixel_11_pro_xl
    """.trimIndent()

    val parsed = SpoofPropParser.parse(sample, PropSourceType.BUNDLED_TEMPLATE)
    assertEquals(2, parsed.profiles.size)
    assertEquals(2, parsed.mappings.size)

    val fold = parsed.findProfile("galaxyzfold5")
    assertNotNull(fold)
    assertEquals("Galaxy Z Fold 5", fold!!.displayName)
    assertEquals("SM-F9460", fold.model)

    val resolved = parsed.resolveProfileForPackage("com.tencent.ig")
    assertEquals("galaxyzfold5", resolved?.id)

    val serialized = SpoofPropParser.serialize(parsed)
    val reparsed = SpoofPropParser.parse(serialized, PropSourceType.BUNDLED_TEMPLATE)
    assertEquals(parsed.profiles.size, reparsed.profiles.size)
    assertEquals(parsed.mappings, reparsed.mappings)
  }

  @Test
  fun parseHandlesEmptyTemplateProfileWithoutAddingBlankKeys() {
    val sample = """
      # Galaxy Z Fold 5
      [profile.galaxyzfold5]
      manufacturer=samsung
      brand=samsung
      device=q5q
      model=SM-F9460
      name=q5qzs

      # Exemplo
      [profile.exemplo]
      manufacturer=
      brand=
      device=
      model=
      name=
      build_id=
      incremental=
      type=
      tags=
      fingerprint=
      security_patch=
      release=
      device_initial_sdk_int=
      board=
    """.trimIndent()

    val parsed = SpoofPropParser.parse(sample, PropSourceType.SYSTEM_PRODUCT)
    assertEquals(2, parsed.profiles.size)
    val fold = parsed.findProfile("galaxyzfold5")!!
    val example = parsed.findProfile("exemplo")!!
    assertEquals(false, fold.isEmptyTemplate)
    assertEquals(true, example.isEmptyTemplate)
    assertEquals(0, example.toPropMap().size)
    assertEquals(true, example.isFixedSystem)
  }
}
