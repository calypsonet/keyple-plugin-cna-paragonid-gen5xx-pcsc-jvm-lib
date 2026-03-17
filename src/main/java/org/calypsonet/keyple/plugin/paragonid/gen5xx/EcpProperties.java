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

import org.eclipse.keyple.core.util.Assert;

/**
 * The EcpProperties class represents the properties related to the ECP system. It holds two
 * configuration options: VasupA and VasupB.
 *
 * <p>Note: VASUP stands for Value-Added Service wake UP.
 *
 * @since 1.0.0
 */
public class EcpProperties {
  private final VasupConfig vasupConfigA;
  private final VasupConfig vasupConfigB;

  /**
   * {@code VasupConfig} is an enumeration representing the different possible settings of VASUP
   * (type A or B) in a polling loop.
   *
   * @since 1.0.0
   */
  public enum VasupConfig {
    /**
     * No VASUP frame within the polling loop.
     *
     * @since 1.0.0
     */
    DISABLED,
    /**
     * Insert VASUP frame within the polling loop, no RF reset is performed.
     *
     * @since 1.0.0
     */
    ENABLED,
    /**
     * Insert VASUP frame within the polling loop, an RF reset is performed after the VASUP frame.
     *
     * @since 1.0.0
     */
    ENABLED_WITH_RESET_AFTER
  }

  /**
   * Constructs a new instance of the EcpProperties class with the given {@link VasupConfig} for
   * type A and B.
   *
   * @param vasupConfigA An instance of the {@link VasupConfig} enum.
   * @param vasupConfigB An instance of the {@link VasupConfig} enum.
   * @throws IllegalArgumentException if one of the arguments is null.
   * @since 1.0.0
   */
  public EcpProperties(VasupConfig vasupConfigA, VasupConfig vasupConfigB) {
    Assert.getInstance()
        .notNull(vasupConfigA, "vasupConfigA")
        .notNull(vasupConfigB, "vasupConfigB");
    this.vasupConfigA = vasupConfigA;
    this.vasupConfigB = vasupConfigB;
  }

  /**
   * Constructs a new instance of the EcpProperties class using the status bytes for Vasup
   * configurations for type A and B. This constructor translates the provided byte values into
   * {@link VasupConfig} instances by interpreting the bits in the bytes to determine the Vasup
   * configurations. The first byte is used for the configuration of type A, and the second byte is
   * for the configuration of type B.
   *
   * @param vasupStatusByteA The status byte representing the Vasup configuration for type A.
   * @param vasupStatusByteB The status byte representing the Vasup configuration for type B.
   * @throws IllegalArgumentException if the byte values do not represent valid Vasup
   *     configurations.
   * @since 1.0.0
   */
  EcpProperties(byte vasupStatusByteA, byte vasupStatusByteB) {
    this.vasupConfigA = getVasupConfigFromStatusByte(vasupStatusByteA);
    this.vasupConfigB = getVasupConfigFromStatusByte(vasupStatusByteB);
  }

  /**
   * Returns the VasupA enum value.
   *
   * @return the VasupA enum value.
   * @since 1.0.0
   */
  public VasupConfig getVasupConfigA() {
    return vasupConfigA;
  }

  /**
   * Returns the VasupB enum value.
   *
   * @return the VasupB enum value.
   * @since 1.0.0
   */
  public VasupConfig getVasupConfigB() {
    return vasupConfigB;
  }

  /**
   * Converts a {@link VasupConfig} enum value into its corresponding status byte representation.
   *
   * @param config The {@link VasupConfig} enum value to convert.
   * @return The byte representation of the given {@link VasupConfig} value.
   * @since 1.0.0
   */
  static byte getStatusByteFromVasupConfig(VasupConfig config) {
    switch (config) {
      case DISABLED:
        return 0b00000000; // Both bit 0 and bit 1 are 0
      case ENABLED:
        return 0b00000001; // Bit 0 is 1, bit 1 is 0
      case ENABLED_WITH_RESET_AFTER:
        return 0b00000011; // Both bit 0 and bit 1 are 1
      default:
        throw new IllegalArgumentException("Unknown VasupConfig: " + config);
    }
  }

  /**
   * Return the VASUP configuration from the status byte provided by the reader.
   *
   * @param statusByte The status byte.
   * @return The VASUP configuration.
   */
  private VasupConfig getVasupConfigFromStatusByte(byte statusByte) {
    boolean isVasupEnabled = (statusByte & 0b00000001) != 0;
    boolean isResetRequired = (statusByte & 0b00000010) != 0;

    if (!isVasupEnabled) {
      return VasupConfig.DISABLED;
    } else if (isResetRequired) {
      return VasupConfig.ENABLED_WITH_RESET_AFTER;
    } else {
      return VasupConfig.ENABLED;
    }
  }
}
