/* **************************************************************************************
 * Copyright (c) 2023 SNCF https://www.sncf.com/
 *
 * All rights reserved. This program and the accompanying materials
 * are made available solely under the terms of a private license.
 * Unauthorized copying of this file, via any medium, is strictly prohibited.
 * Proprietary and confidential.
 ************************************************************************************** */
package org.calypsonet.keyple.plugin.paragonid.gen5xx;

import static org.calypsonet.keyple.plugin.paragonid.gen5xx.FirmwareCscCommandId.SOFTWARE_VERSION;
import static org.calypsonet.keyple.plugin.paragonid.gen5xx.ParagonIDGen5xxDevice.StorageType.NON_VOLATILE;

import java.io.IOException;
import java.util.Arrays;
import javax.smartcardio.Card;
import javax.smartcardio.CardException;
import javax.smartcardio.CardTerminal;
import org.eclipse.keyple.core.plugin.ReaderIOException;
import org.eclipse.keyple.core.util.Assert;
import org.eclipse.keyple.core.util.HexUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Implementation of {@link ParagonIDGen5xxDevice}.
 *
 * @since 2.0.0
 */
class ParagonIDGen5xxDeviceAdapter implements ParagonIDGen5xxDevice {

  private static final Logger logger = LoggerFactory.getLogger(ParagonIDGen5xxDeviceAdapter.class);
  private static final int SCARD_CTL_CODE_WINDOWS = 0x00310000 | (3500 << 2);
  private static final int SCARD_CTL_CODE_OTHERS = 0x42000000 | 1;
  private static final int SCARD_CTL_CODE;
  private static final String STORAGE_TYPE = "storageType";

  static {
    if (System.getProperty("os.name").toLowerCase().contains("win")) {
      SCARD_CTL_CODE = SCARD_CTL_CODE_WINDOWS;
    } else {
      SCARD_CTL_CODE = SCARD_CTL_CODE_OTHERS;
    }
  }

  private static final int CCID_SERIAL_NUMBER_LENGTH = 8;
  private static final int CCID_SERIAL_NUMBER_EEPROM_OFFSET = 0x23;

  private final CardTerminal terminal;
  private final FirmwareCommandSender firmwareCommandSender;
  private final String name;

  /**
   * Constructor.
   *
   * @param terminal The smartcard.io card terminal.
   * @since 2.0.0
   */
  ParagonIDGen5xxDeviceAdapter(CardTerminal terminal) {
    this.terminal = terminal;
    this.name = terminal.getName();
    this.firmwareCommandSender = new FirmwareCommandSender(this);
  }

  /**
   * Returns the name of the underlying terminal.
   *
   * @return A not null string.
   * @since 2.0.0
   */
  String getName() {
    return name;
  }

  /**
   * Returns the {@link FirmwareCommandSender} associated with this device.
   *
   * @return A not null {@link FirmwareCommandSender}.
   * @since 2.0.0
   */
  FirmwareCommandSender getFirmwareCommandSender() {
    return firmwareCommandSender;
  }

  /**
   * Transmits a control command to the reader using a direct PC/SC connection.
   *
   * @param command The command payload.
   * @return The response from the reader.
   * @throws ReaderIOException If the communication with the reader failed.
   * @since 2.0.0
   */
  byte[] transmitControlCommand(byte[] command) throws ReaderIOException {
    Assert.getInstance().notNull(command, "command");
    try {
      Card virtualCard = terminal.connect("DIRECT");
      byte[] response = virtualCard.transmitControlCommand(SCARD_CTL_CODE, command);
      virtualCard.disconnect(false);
      return response;
    } catch (CardException e) {
      throw new ReaderIOException("Reader failure.", e);
    }
  }

  /**
   * {@inheritDoc}
   *
   * @since 2.0.0
   */
  @Override
  public String readFirmwareVersion() throws IOException {
    byte[] firmwareVersionBytes;
    try {
      firmwareVersionBytes = firmwareCommandSender.send(new FirmwareCommand(SOFTWARE_VERSION));
    } catch (ReaderIOException e) {
      throw new IOException("An error occurred while reading firmware version", e);
    }
    return new String(firmwareVersionBytes);
  }

  /**
   * {@inheritDoc}
   *
   * @since 2.0.0
   */
  @Override
  public byte[] readCcidSerialNumber() throws IOException {
    return readFromEeprom(CCID_SERIAL_NUMBER_EEPROM_OFFSET, CCID_SERIAL_NUMBER_LENGTH);
  }

  /**
   * {@inheritDoc}
   *
   * @since 2.0.0
   */
  @Override
  public void writeCcidSerialNumber(byte[] serialNumber) throws IOException {
    Assert.getInstance()
        .notNull(serialNumber, "serialNumber")
        .isEqual(serialNumber.length, 8, "serialNumber");
    writeToEeprom(CCID_SERIAL_NUMBER_EEPROM_OFFSET, serialNumber);
  }

  /**
   * {@inheritDoc}
   *
   * @since 2.0.0
   */
  @Override
  public byte[] readVasupValue(StorageType storageType) throws IOException {
    Assert.getInstance().notNull(storageType, STORAGE_TYPE);
    byte[] firmwareResponse;
    try {
      firmwareResponse =
          firmwareCommandSender.send(
              new FirmwareCommand(
                  FirmwareCscCommandId.READ_VASUP_VALUE,
                  new byte[] {(byte) (storageType == NON_VOLATILE ? 0 : 1)}));
    } catch (ReaderIOException e) {
      throw new IOException("An error occurred while reading VASUP value", e);
    }
    if (firmwareResponse.length < 7 || firmwareResponse.length > 22) {
      throw new IOException("Bad length in response to read VASUP: " + firmwareResponse.length);
    }
    return Arrays.copyOfRange(firmwareResponse, 2, firmwareResponse.length);
  }

  /**
   * {@inheritDoc}
   *
   * @since 2.0.0
   */
  @Override
  public void writeVasupValue(StorageType storageType, byte[] vasupValue) throws IOException {
    Assert.getInstance()
        .notNull(storageType, STORAGE_TYPE)
        .notNull(vasupValue, "vasupValue")
        .isInRange(vasupValue.length, 5, 20, "vasupValue length");
    byte[] firmwareData = new byte[2 + vasupValue.length];
    firmwareData[0] = (byte) (storageType == NON_VOLATILE ? 0 : 1);
    firmwareData[1] = (byte) vasupValue.length;
    System.arraycopy(vasupValue, 0, firmwareData, 2, vasupValue.length);
    try {
      firmwareCommandSender.send(
          new FirmwareCommand(FirmwareCscCommandId.WRITE_VASUP_VALUE, firmwareData));
    } catch (ReaderIOException e) {
      throw new IOException("An error occurred while writing VASUP value", e);
    }
  }

  /**
   * {@inheritDoc}
   *
   * @since 2.0.0
   */
  @Override
  public EcpProperties readEcpProperties(StorageType storageType) throws IOException {
    Assert.getInstance().notNull(storageType, STORAGE_TYPE);
    byte[] firmwareResponse;
    try {
      firmwareResponse =
          firmwareCommandSender.send(
              new FirmwareCommand(
                  FirmwareCscCommandId.READ_ECP_PROPERTIES,
                  new byte[] {(byte) (storageType == NON_VOLATILE ? 0 : 1)}));
    } catch (ReaderIOException e) {
      throw new IOException("An error occurred while reading ECP properties", e);
    }
    if (firmwareResponse.length != 3) {
      throw new IOException(
          "Bad length in response to read ECP properties: " + firmwareResponse.length);
    }
    return new EcpProperties(firmwareResponse[1], firmwareResponse[2]);
  }

  /**
   * {@inheritDoc}
   *
   * @since 2.0.0
   */
  @Override
  public void writeEcpProperties(StorageType storageType, EcpProperties ecpProperties)
      throws IOException {
    Assert.getInstance().notNull(storageType, STORAGE_TYPE).notNull(ecpProperties, "ecpProperties");
    try {
      firmwareCommandSender.send(
          new FirmwareCommand(
              FirmwareCscCommandId.WRITE_ECP_PROPERTIES,
              new byte[] {
                (byte) (storageType == NON_VOLATILE ? 0 : 1),
                EcpProperties.getStatusByteFromVasupConfig(ecpProperties.getVasupConfigA()),
                EcpProperties.getStatusByteFromVasupConfig(ecpProperties.getVasupConfigB())
              }));
    } catch (ReaderIOException e) {
      throw new IOException("An error occurred while writing ECP properties", e);
    }
  }

  /**
   * Reads data from the EEPROM starting from the specified index and returns it as an array of
   * bytes.
   *
   * @param startIndex the starting index of the EEPROM to read from
   * @param numBytes the number of bytes to read from the EEPROM
   * @return an array of bytes containing the data read from the EEPROM
   * @throws IOException if there are any issues reading from the EEPROM
   */
  private byte[] readFromEeprom(int startIndex, int numBytes) throws IOException {
    byte[] result = new byte[numBytes];
    for (int i = 0; i < numBytes; i++) {
      byte[] firmwareResponse;
      try {
        firmwareResponse =
            firmwareCommandSender.send(
                new FirmwareCommand(
                    FirmwareCscCommandId.READ_CONFIG_EEPROM, new byte[] {(byte) (startIndex + i)}));
      } catch (ReaderIOException e) {
        throw new IOException("An error occurred while reading device EEPROM", e);
      }
      result[i] = firmwareResponse[1];
    }
    return result;
  }

  /**
   * Writes data to EEPROM starting from the specified index.
   *
   * @param startIndex the starting index in EEPROM to write the data
   * @param data the data to be written to EEPROM
   * @throws IOException if there is an error while writing to EEPROM
   */
  private void writeToEeprom(int startIndex, byte[] data) throws IOException {
    Assert.getInstance().notNull(data, "data");
    int dataLength = data.length;
    for (int i = 0; i < dataLength; i++) {
      byte[] firmwareResponse;
      try {
        firmwareResponse =
            firmwareCommandSender.send(
                new FirmwareCommand(
                    FirmwareCscCommandId.WRITE_CONFIG_EEPROM,
                    new byte[] {(byte) (startIndex + i), data[i]}));
      } catch (ReaderIOException e) {
        throw new IOException("An error occurred while writing device EEPROM", e);
      }
      if (firmwareResponse[0] != 1) {
        throw new IOException(
            "Invalid execution status while writing device EEPROM: "
                + HexUtil.toHex(firmwareResponse[0]));
      }
    }
  }
}
