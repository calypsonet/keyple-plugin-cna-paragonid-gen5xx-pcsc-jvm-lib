/* **************************************************************************************
 * Copyright (c) 2026 Calypso Networks Association https://www.calypsonet.org/
 * Copyright (c) 2023 SNCF https://www.sncf.com/
 *
 * See the NOTICE file(s) distributed with this work for additional information
 * regarding copyright ownership.
 *
 * This program and the accompanying materials are made available under the terms of the
 * Eclipse Public License 2.0 which is available at http://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 ************************************************************************************** */
package org.calypsonet.keyple.plugin.paragonid.gen5xx;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EcpPropertiesTest {

  // ── Public constructor (enum) ────────────────────────────────────────────

  @Test
  void constructor_enum_storesValues() {
    EcpProperties props =
        new EcpProperties(EcpProperties.VasupConfig.ENABLED, EcpProperties.VasupConfig.DISABLED);
    assertThat(props.getVasupConfigA()).isEqualTo(EcpProperties.VasupConfig.ENABLED);
    assertThat(props.getVasupConfigB()).isEqualTo(EcpProperties.VasupConfig.DISABLED);
  }

  @Test
  void constructor_enum_nullA_throwsIllegalArgumentException() {
    assertThatThrownBy(() -> new EcpProperties(null, EcpProperties.VasupConfig.DISABLED))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void constructor_enum_nullB_throwsIllegalArgumentException() {
    assertThatThrownBy(() -> new EcpProperties(EcpProperties.VasupConfig.ENABLED, null))
        .isInstanceOf(IllegalArgumentException.class);
  }

  // ── Package-private constructor (bytes) ─────────────────────────────────

  @Test
  void constructor_bytes_disabled_returnsDisabled() {
    EcpProperties props = new EcpProperties((byte) 0x00, (byte) 0x00);
    assertThat(props.getVasupConfigA()).isEqualTo(EcpProperties.VasupConfig.DISABLED);
    assertThat(props.getVasupConfigB()).isEqualTo(EcpProperties.VasupConfig.DISABLED);
  }

  @Test
  void constructor_bytes_enabled_returnsEnabled() {
    EcpProperties props = new EcpProperties((byte) 0x01, (byte) 0x01);
    assertThat(props.getVasupConfigA()).isEqualTo(EcpProperties.VasupConfig.ENABLED);
    assertThat(props.getVasupConfigB()).isEqualTo(EcpProperties.VasupConfig.ENABLED);
  }

  @Test
  void constructor_bytes_enabledWithReset_returnsEnabledWithReset() {
    EcpProperties props = new EcpProperties((byte) 0x03, (byte) 0x03);
    assertThat(props.getVasupConfigA())
        .isEqualTo(EcpProperties.VasupConfig.ENABLED_WITH_RESET_AFTER);
    assertThat(props.getVasupConfigB())
        .isEqualTo(EcpProperties.VasupConfig.ENABLED_WITH_RESET_AFTER);
  }

  @Test
  void constructor_bytes_mixedValues() {
    EcpProperties props = new EcpProperties((byte) 0x01, (byte) 0x03);
    assertThat(props.getVasupConfigA()).isEqualTo(EcpProperties.VasupConfig.ENABLED);
    assertThat(props.getVasupConfigB())
        .isEqualTo(EcpProperties.VasupConfig.ENABLED_WITH_RESET_AFTER);
  }

  @Test
  void constructor_bytes_bit1SetWithoutBit0_isTreatedAsDisabled() {
    // bit0=0 -> VASUP not enabled -> DISABLED regardless of bit1
    EcpProperties props = new EcpProperties((byte) 0x02, (byte) 0x02);
    assertThat(props.getVasupConfigA()).isEqualTo(EcpProperties.VasupConfig.DISABLED);
    assertThat(props.getVasupConfigB()).isEqualTo(EcpProperties.VasupConfig.DISABLED);
  }

  // ── getStatusByteFromVasupConfig ─────────────────────────────────────────

  @Test
  void getStatusByte_disabled_returnsZero() {
    assertThat(EcpProperties.getStatusByteFromVasupConfig(EcpProperties.VasupConfig.DISABLED))
        .isEqualTo((byte) 0b00000000);
  }

  @Test
  void getStatusByte_enabled_returnsOne() {
    assertThat(EcpProperties.getStatusByteFromVasupConfig(EcpProperties.VasupConfig.ENABLED))
        .isEqualTo((byte) 0b00000001);
  }

  @Test
  void getStatusByte_enabledWithReset_returnsThree() {
    assertThat(
            EcpProperties.getStatusByteFromVasupConfig(
                EcpProperties.VasupConfig.ENABLED_WITH_RESET_AFTER))
        .isEqualTo((byte) 0b00000011);
  }

  // ── Round-trip: enum -> byte -> enum ──────────────────────────────────────

  @ParameterizedTest
  @CsvSource({"DISABLED", "ENABLED", "ENABLED_WITH_RESET_AFTER"})
  void roundTrip_enumToByteToEnum(String configName) {
    EcpProperties.VasupConfig original = EcpProperties.VasupConfig.valueOf(configName);
    byte statusByte = EcpProperties.getStatusByteFromVasupConfig(original);
    EcpProperties props = new EcpProperties(statusByte, statusByte);
    assertThat(props.getVasupConfigA()).isEqualTo(original);
    assertThat(props.getVasupConfigB()).isEqualTo(original);
  }
}
