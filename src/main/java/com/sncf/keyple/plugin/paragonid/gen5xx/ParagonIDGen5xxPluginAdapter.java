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
import java.util.HashSet;
import java.util.Set;
import javax.smartcardio.CardException;
import javax.smartcardio.CardTerminal;
import javax.smartcardio.CardTerminals;
import javax.smartcardio.TerminalFactory;
import org.eclipse.keyple.core.plugin.PluginIOException;
import org.eclipse.keyple.core.plugin.spi.PluginSpi;
import org.eclipse.keyple.core.plugin.spi.reader.ReaderSpi;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class ParagonIDGen5xxPluginAdapter implements ParagonIDGen5xxPlugin, PluginSpi {
  private static final Logger logger = LoggerFactory.getLogger(ParagonIDGen5xxPluginAdapter.class);
  private static final String PARAGON_ID_GEN_5_XX_READER_IDENTIFIER = "GEN5XX";
  private final Set<ReaderSpi> readerSpis = new HashSet<>(5);

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public String getName() {
    return ParagonIDGen5xxConstants.PLUGIN_NAME;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public Set<ReaderSpi> searchAvailableReaders() throws PluginIOException {
    CardTerminals terminals = TerminalFactory.getDefault().terminals();
    try {
      for (CardTerminal terminal : terminals.list()) {
        processTerminal(terminal);
      }
    } catch (CardException e) {
      logger.error("Error while getting the available readers", e);
      throw new PluginIOException("Error while getting the available readers", e);
    }
    return readerSpis;
  }

  private void processTerminal(CardTerminal terminal) {
    ParagonIDGen5xxContactlessReaderAdapter contactlessReader =
        new ParagonIDGen5xxContactlessReaderAdapter(terminal);
    String firmwareVersion;
    try {
      firmwareVersion = contactlessReader.readFirmwareVersion();
    } catch (IOException e) {
      // not a compliant reader
      return;
    }
    if (!firmwareVersion.toUpperCase().contains(PARAGON_ID_GEN_5_XX_READER_IDENTIFIER)) {
      // bad reader type
      logger.error("Bad reader version string: {}", firmwareVersion);
      return;
    }
    logger.info("Firmware version: {}", firmwareVersion);
    readerSpis.add(contactlessReader);
    for (byte i = 1; i <= 4; i++) {
      readerSpis.add(
          new ParagonIDGen5xxContactReaderAdapter(
              i, contactlessReader.getName(), contactlessReader.getFirmwareCommandSender()));
    }
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public void onUnregister() {
    // NO OPERATION
  }
}
