/* **************************************************************************************
 * Copyright (c) 2023 SNCF https://www.sncf.com/
 *
 * All rights reserved. This program and the accompanying materials
 * are made available solely under the terms of a private license.
 * Unauthorized copying of this file, via any medium, is strictly prohibited.
 * Proprietary and confidential.
 ************************************************************************************** */
package com.sncf.keyple.plugin.paragonid.gen5xx;

import java.io.IOException;
import javax.smartcardio.Card;
import org.eclipse.keyple.core.common.KeypleReaderExtension;

/**
 * Paragon ID GEN5XX contactless reader specific {@link KeypleReaderExtension}.
 *
 * @since 1.0.0
 */
public interface ParagonIDGen5xxContactlessReader extends KeypleReaderExtension {

  /**
   * Connection mode to indicate if the application is willing to share the card with other
   * applications.
   *
   * <p>Corresponds to the beginExclusive() and endExclusive() methods of smartcard.io and, at a
   * lower level, to the connection mode defined by PC/SC and used in the SCardConnect function.
   *
   * @since 1.0.0
   */
  enum SharingMode {
    /**
     * Allows simultaneous access to the card
     *
     * @since 1.0.0
     */
    SHARED,
    /**
     * Requests exclusive access to the card
     *
     * @since 1.0.0
     */
    EXCLUSIVE
  }

  /**
   * Available transmission protocols as defined by the PC/SC standard.
   *
   * @since 1.0.0
   */
  enum IsoProtocol {

    /**
     * to connect using any available protocol
     *
     * @since 1.0.0
     */
    ANY("*"),
    /**
     * to connect using T=0 protocol
     *
     * @since 1.0.0
     */
    T0("T=0"),
    /**
     * to connect using T=1 protocol
     *
     * @since 1.0.0
     */
    T1("T=1"),
    /**
     * to connect using T=CL protocol
     *
     * @since 1.0.0
     */
    TCL("T=CL");

    private final String value;

    /**
     * Constructor.
     *
     * <p>Associates the enum value with its corresponding definition in the PC/SC standard.
     *
     * @param value A string
     * @since 1.0.0
     */
    IsoProtocol(String value) {
      this.value = value;
    }

    /**
     * Gets the string expected by smartcard.io / PC/SC to set the card transmission protocol.
     *
     * @return A not empty string.
     * @since 1.0.0
     */
    public String getValue() {
      return value;
    }
  }

  /**
   * Action to be taken after the card is disconnected.
   *
   * @since 1.0.0
   */
  enum DisconnectionMode {
    /**
     * Resets the card
     *
     * @since 1.0.0
     */
    RESET,
    /**
     * Keeps the status of the card unchanged
     *
     * @since 1.0.0
     */
    LEAVE
  }

  /**
   * Changes the PC/SC sharing mode (default value {@link SharingMode#EXCLUSIVE}).
   *
   * <p>This mode will be used when a new {@link Card} is created.
   *
   * <p>If a card is already inserted, changes immediately the mode in the current {@link Card}
   * object.
   *
   * @param sharingMode The {@link SharingMode} to use (must be not null).
   * @return This instance.
   * @throws IllegalArgumentException If sharingMode is null
   * @throws IllegalStateException If the sharing mode setting failed.
   * @since 1.0.0
   */
  ParagonIDGen5xxContactlessReader setSharingMode(SharingMode sharingMode);

  /**
   * Changes the protocol to be used by the PC/SC reader when connecting to the card ({@link
   * IsoProtocol#T0}, {@link IsoProtocol#T1}, or {@link IsoProtocol#TCL}), or {@link
   * IsoProtocol#ANY} to connect using any available protocol (default value {@link
   * IsoProtocol#ANY}).
   *
   * @param isoProtocol The {@link IsoProtocol} to use (must be not null).
   * @return This instance.
   * @throws IllegalArgumentException If isoProtocol is null
   * @since 1.0.0
   */
  ParagonIDGen5xxContactlessReader setIsoProtocol(IsoProtocol isoProtocol);

  /**
   * Changes the action to be taken after disconnection (default value {@link
   * DisconnectionMode#RESET}).
   *
   * <p>The card is either reset or left as is.
   *
   * @param disconnectionMode The {@link DisconnectionMode} to use (must be not null).
   * @return This instance.
   * @throws IllegalArgumentException If disconnectionMode is null
   * @since 1.0.0
   */
  ParagonIDGen5xxContactlessReader setDisconnectionMode(DisconnectionMode disconnectionMode);

  /**
   * Reads the firmware version of the device.
   *
   * @return The firmware version as a string.
   * @throws IOException if there is an error reading the firmware version.
   * @since 1.0.0
   */
  String readFirmwareVersion() throws IOException;

  /**
   * Reads the CCID serial number of the device.
   *
   * @return The CCID serial number as an 8-byte long byte array.
   * @throws IOException if there is an error reading the CCID serial number.
   * @since 1.0.0
   */
  byte[] readCcidSerialNumber() throws IOException;

  /**
   * Writes the 8-byte long CCID serial number of the device.
   *
   * @param serialNumber The CCID serial number to be written, specified as an 8-byte long byte
   *     array.
   * @throws IOException if there is an error writing the CCID serial number.
   * @since 1.0.0
   */
  void writeSerialNumber(byte[] serialNumber) throws IOException;

  /**
   * Enumeration representing the different types of data storage. Used to specify whether data
   * should be stored in a volatile or non-volatile manner.
   *
   * @since 1.0.0
   */
  enum StorageType {
    /**
     * Volatile storage in RAM. Data stored in volatile storage is lost when the device is turned
     * off or restarted.
     *
     * @since 1.0.0
     */
    VOLATILE,

    /**
     * Non-volatile storage in EEPROM. Data stored in non-volatile storage is retained even after
     * the device is turned off or restarted.
     *
     * @since 1.0.0
     */
    NON_VOLATILE
  }

  /**
   * Reads the value of the VASUP (Value Added Service wake Up frame) from the device.
   *
   * @param storageType The type of storage.
   * @return The value of the VASUP as a byte array which ranges from 5 to 20 in size.
   * @throws IllegalArgumentException if the argument is null.
   * @throws IOException if there is an error reading the VASUP value.
   * @since 1.0.0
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
   * @since 1.0.0
   */
  void writeVasupValue(StorageType storageType, byte[] vasupValue) throws IOException;

  /**
   * Reads the ECP (Enhanced Contactless Polling) properties from the device.
   *
   * @param storageType The type of storage.
   * @return The ECP properties read from the device.
   * @throws IllegalArgumentException if the argument is null.
   * @throws IOException if there is an error reading the ECP properties.
   * @since 1.0.0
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
   * @since 1.0.0
   * @see EcpProperties
   */
  void writeEcpProperties(StorageType storageType, EcpProperties ecpProperties) throws IOException;
}
