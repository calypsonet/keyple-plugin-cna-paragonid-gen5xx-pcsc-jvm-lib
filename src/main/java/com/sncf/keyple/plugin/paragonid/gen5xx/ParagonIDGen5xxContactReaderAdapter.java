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

  /**
   * Constructs a new {@code IalContactReaderAdapter} instance associated with the specified slot
   * number and card terminal.
   *
   * @param slotNumber The slot number of the card reader (1, 2, 3, or 4).
   * @param firmwareCommandSender The contactless reader associated with this contact reader.
   * @throws IllegalArgumentException if the slot number is invalid (not 1, 2, 3, or 4).
   * @since 1.0.0
   */
  ParagonIDGen5xxContactReaderAdapter(
      byte slotNumber, FirmwareCommandSender firmwareCommandSender) {
    this.slotNumber = slotNumber;
    this.firmwareCommandSender = firmwareCommandSender;
    readerName = "CONTACT SLOT " + (slotNumber - 1);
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
    byte[] resetCommandParam = new byte[] {slotNumber, 0, 1};
    byte[] samResponse =
        firmwareCommandSender.send(new FirmwareCommand(RESET_SAM, resetCommandParam));
    logger.info("SAM Reset {}", HexUtil.toHex(samResponse));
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
    return null;
  }

  @Override
  public byte[] transmitApdu(byte[] bytes) throws ReaderIOException, CardIOException {
    return new byte[0];
  }

  @Override
  public boolean isContactless() {
    return false;
  }

  @Override
  public void onUnregister() {}
}
