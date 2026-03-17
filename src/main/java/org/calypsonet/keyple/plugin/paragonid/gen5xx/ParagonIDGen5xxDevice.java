/* **************************************************************************************
 * Copyright (c) 2023 Calypso Networks Association https://www.calypsonet.org/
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

import java.io.IOException;
import org.eclipse.keyple.core.common.KeyplePluginExtension;

/**
 * Paragon ID GEN5XX device providing access to proprietary firmware settings.
 *
 * @since 2.0.0
 */
public interface ParagonIDGen5xxDevice extends KeyplePluginExtension {

  /**
   * Enumeration representing the different types of data storage. Used to specify whether data
   * should be stored in a volatile or non-volatile manner.
   *
   * @since 2.0.0
   */
  enum StorageType {
    /**
     * Volatile storage in RAM. Data stored in volatile storage is lost when the device is turned
     * off or restarted.
     *
     * @since 2.0.0
     */
    VOLATILE,

    /**
     * Non-volatile storage in EEPROM. Data stored in non-volatile storage is retained even after
     * the device is turned off or restarted.
     *
     * @since 2.0.0
     */
    NON_VOLATILE
  }

  /**
   * Reads the firmware version of the device.
   *
   * @return The firmware version as a string.
   * @throws IOException if there is an error reading the firmware version.
   * @since 2.0.0
   */
  String readFirmwareVersion() throws IOException;

  /**
   * Reads the CCID serial number of the device.
   *
   * @return The CCID serial number as an 8-byte long byte array.
   * @throws IOException if there is an error reading the CCID serial number.
   * @since 2.0.0
   */
  byte[] readCcidSerialNumber() throws IOException;

  /**
   * Writes the 8-byte long CCID serial number of the device.
   *
   * @param serialNumber The CCID serial number to be written, specified as an 8-byte long byte
   *     array.
   * @throws IOException if there is an error writing the CCID serial number.
   * @since 2.0.0
   */
  void writeCcidSerialNumber(byte[] serialNumber) throws IOException;

  /**
   * Reads the value of the VASUP (Value Added Service wake Up frame) from the device.
   *
   * @param storageType The type of storage.
   * @return The value of the VASUP as a byte array which ranges from 5 to 20 in size.
   * @throws IllegalArgumentException if the argument is null.
   * @throws IOException if there is an error reading the VASUP value.
   * @since 2.0.0
   */
  byte[] readVasupValue(StorageType storageType) throws IOException;

  /**
   * Writes the value of the VASUP (Value Added Service wake Up frame) to the device.
   *
   * @param storageType The type of storage.
   * @param vasupValue The value of the VASUP to be written, represented as a byte array. Size of
   *     this array should be between 5 and 20.
   * @throws IllegalArgumentException if an argument is null or if the provided byte array is null,
   *     less than 5 bytes, or more than 20 bytes.
   * @throws IOException if there is an error writing the VASUP value.
   * @since 2.0.0
   */
  void writeVasupValue(StorageType storageType, byte[] vasupValue) throws IOException;

  /**
   * Reads the ECP (Enhanced Contactless Polling) properties from the device.
   *
   * @param storageType The type of storage.
   * @return The ECP properties read from the device.
   * @throws IllegalArgumentException if the argument is null.
   * @throws IOException if there is an error reading the ECP properties.
   * @since 2.0.0
   * @see EcpProperties
   */
  EcpProperties readEcpProperties(StorageType storageType) throws IOException;

  /**
   * Writes the given ECP (Enhanced Contactless Polling) properties to the device.
   *
   * @param storageType The type of storage.
   * @param ecpProperties The EcpProperties object to write.
   * @throws IllegalArgumentException if an argument is null.
   * @throws IOException if there is an error writing the ECP properties.
   * @since 2.0.0
   * @see EcpProperties
   */
  void writeEcpProperties(StorageType storageType, EcpProperties ecpProperties) throws IOException;
}
