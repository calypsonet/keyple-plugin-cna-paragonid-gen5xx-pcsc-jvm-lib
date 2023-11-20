/* **************************************************************************************
 * Copyright (c) 2023 SNCF https://www.sncf.com/
 *
 * All rights reserved. This program and the accompanying materials
 * are made available solely under the terms of a private license.
 * Unauthorized copying of this file, via any medium, is strictly prohibited.
 * Proprietary and confidential.
 ************************************************************************************** */
package com.sncf.keyple.plugin.paragonid.gen5xx;

import static com.sncf.keyple.plugin.paragonid.gen5xx.FirmwareCscInstruction.RESET_SAM;
import static com.sncf.keyple.plugin.paragonid.gen5xx.FirmwareCscInstruction.SEND_TO_SAM;

import java.util.Arrays;
import org.eclipse.keyple.core.plugin.CardIOException;
import org.eclipse.keyple.core.plugin.ReaderIOException;
import org.eclipse.keyple.core.plugin.spi.reader.ReaderSpi;
import org.eclipse.keyple.core.util.HexUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class ParagonIDGen5xxContactReaderAdapter implements ParagonIDGen5xxContactReader, ReaderSpi {
  private static final Logger logger =
      LoggerFactory.getLogger(ParagonIDGen5xxContactReaderAdapter.class);
  private final byte slotNumber;
  private final String readerName;

  private final FirmwareCommandSender firmwareCommandSender;
  private String powerOnData;

  /**
   * Constructs a new {@code IalContactReaderAdapter} instance associated with the specified slot
   * number and card terminal.
   *
   * @param slotNumber The slot number of the card reader (1, 2, 3, or 4).
   * @param namePrefix The reader name prefix.
   * @param firmwareCommandSender The contactless reader associated with this contact reader.
   * @throws IllegalArgumentException if the slot number is invalid (not 1, 2, 3, or 4).
   * @since 1.0.0
   */
  ParagonIDGen5xxContactReaderAdapter(
      byte slotNumber, String namePrefix, FirmwareCommandSender firmwareCommandSender) {
    this.slotNumber = slotNumber;
    this.firmwareCommandSender = firmwareCommandSender;
    readerName = namePrefix + " SAM SLOT " + (slotNumber - 1);
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public String getName() {
    return readerName;
  }

  @Override
  public void openPhysicalChannel() throws ReaderIOException, CardIOException {
    byte[] resetCommandParam = new byte[] {slotNumber, 1, 1};
    powerOnData = null;
    byte[] samResponse =
        firmwareCommandSender.send(new FirmwareCommand(RESET_SAM, resetCommandParam));
    if (samResponse == null || samResponse.length < 3) {
      throw new ReaderIOException("Bad response to RESET command");
    }
    if (samResponse[0] == (byte) 0xFF) {
      throw new CardIOException("No response from the card after RESET");
    }
    int atrLength = samResponse.length - 2;
    byte[] atr = new byte[atrLength];
    System.arraycopy(samResponse, 2, atr, 0, atrLength);
    powerOnData = HexUtil.toHex(atr);
  }

  @Override
  public void closePhysicalChannel() throws ReaderIOException {}

  @Override
  public boolean isPhysicalChannelOpen() {
    return false;
  }

  @Override
  public boolean checkCardPresence() {
    return true;
  }

  @Override
  public String getPowerOnData() {
    return powerOnData;
  }

  @Override
  public byte[] transmitApdu(byte[] apduIn) throws ReaderIOException, CardIOException {
    byte[] sendToSamCommandParam = new byte[apduIn.length + 3];
    sendToSamCommandParam[0] = slotNumber;
    sendToSamCommandParam[1] = (byte) (apduIn.length + 1);
    System.arraycopy(apduIn, 0, sendToSamCommandParam, 2, apduIn.length);
    byte direction;
    // if APDU length is 4, it is only command without data and response.
    if (apduIn.length == 4) {
      direction = 1; // Ingoing
    } else if (apduIn.length <= 5) {
      // If there is Le byte
      direction = 2; // Outgoing
    } else {
      // There are more than 5 bytes in APDU, Lc byte is included
      int lc = apduIn[4] & 0xFF;
      if (lc + 5 == apduIn.length) {
        // If total length equals to Lc+5 (CLA, INS, P1, P2, Lc, Data)
        direction = 1; // Ingoing
      } else if (lc + 6 == apduIn.length) {
        // If total length equals to Lc+6 (CLA, INS, P1, P2, Lc, Data, Le)
        direction = 3; // In and Outgoing
      } else {
        throw new IllegalArgumentException(
            "APDU length doesn't match expected length from Lc value");
      }
    }
    sendToSamCommandParam[apduIn.length + 2] = direction;
    byte[] samResponse =
        firmwareCommandSender.send(new FirmwareCommand(SEND_TO_SAM, sendToSamCommandParam));
    if (samResponse[0] == 0) {
      return Arrays.copyOfRange(samResponse, 2, samResponse.length);
    }
    throw new CardIOException("Unexpectec command status: " + HexUtil.toHex(samResponse[0]));
  }

  @Override
  public boolean isContactless() {
    return false;
  }

  @Override
  public void onUnregister() {}
}
