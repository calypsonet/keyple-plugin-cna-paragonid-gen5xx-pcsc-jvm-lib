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
package org.calypsonet.keyple.example.card.calypso.paragonidgen5xx;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.calypsonet.keyple.plugin.paragonid.gen5xx.ParagonIDGen5xxDevice;
import org.calypsonet.keyple.plugin.paragonid.gen5xx.ParagonIDGen5xxPlugin;
import org.calypsonet.keyple.plugin.paragonid.gen5xx.ParagonIDGen5xxPluginFactoryProvider;
import org.eclipse.keyple.card.calypso.CalypsoExtensionService;
import org.eclipse.keyple.card.calypso.crypto.legacysam.LegacySamExtensionService;
import org.eclipse.keyple.card.calypso.crypto.legacysam.LegacySamUtil;
import org.eclipse.keyple.core.service.Plugin;
import org.eclipse.keyple.core.service.SmartCardService;
import org.eclipse.keyple.core.service.SmartCardServiceProvider;
import org.eclipse.keyple.core.util.HexUtil;
import org.eclipse.keyple.plugin.pcsc.PcscCardCommunicationProtocol;
import org.eclipse.keyple.plugin.pcsc.PcscPluginFactoryBuilder;
import org.eclipse.keyple.plugin.pcsc.PcscReader;
import org.eclipse.keypop.calypso.card.CalypsoCardApiFactory;
import org.eclipse.keypop.calypso.card.WriteAccessLevel;
import org.eclipse.keypop.calypso.card.card.CalypsoCard;
import org.eclipse.keypop.calypso.card.transaction.SymmetricCryptoSecuritySetting;
import org.eclipse.keypop.calypso.crypto.legacysam.sam.LegacySam;
import org.eclipse.keypop.reader.CardReader;
import org.eclipse.keypop.reader.ChannelControl;
import org.eclipse.keypop.reader.ConfigurableCardReader;
import org.eclipse.keypop.reader.ReaderApiFactory;
import org.eclipse.keypop.reader.selection.CardSelectionManager;
import org.eclipse.keypop.reader.selection.CardSelectionResult;
import org.eclipse.keypop.reader.selection.IsoCardSelector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Demonstrates Calypso card authentication using a single Paragon ID Gen5xx PC/SC reader for both
 * the contactless card interface and the SAM.
 */
public class Main_CardAuthentication_ParagonIDGen5xx {

  private static final Logger logger =
      LoggerFactory.getLogger(Main_CardAuthentication_ParagonIDGen5xx.class);

  private static final Properties properties = new Properties();

  static {
    try {
      properties.load(
          Thread.currentThread().getContextClassLoader().getResourceAsStream("config.properties"));
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  private static final String AID = properties.getProperty("aid");
  private static final int SAM_SLOT =
      Integer.parseInt(properties.getProperty("samSlot", "0").trim());
  private static final String ISO_CARD_PROTOCOL = "ISO_14443_4_CARD";
  private static final byte SFI_ENVIRONMENT_AND_HOLDER = (byte) 0x07;
  private static final int RECORD_SIZE = 29;

  public static void main(String[] args) {
    logger.info(
        "= Calypso card authentication with a single Paragon ID Gen5xx reader ================");

    // -------------------------------------------------------------------------
    // Step 1 – Register plugins
    // -------------------------------------------------------------------------

    SmartCardService smartCardService = SmartCardServiceProvider.getService();
    ReaderApiFactory readerApiFactory = smartCardService.getReaderApiFactory();

    // The standard PC/SC plugin provides the contactless readers.
    Plugin pcscPlugin = smartCardService.registerPlugin(PcscPluginFactoryBuilder.builder().build());

    // Collect all PC/SC readers so the Paragon ID plugin can associate its SAM
    // readers with their host terminal.
    List<PcscReader> pcscReaders = new ArrayList<>();
    for (String name : pcscPlugin.getReaderNames()) {
      pcscReaders.add(pcscPlugin.getReaderExtension(PcscReader.class, name));
    }

    // The Paragon ID plugin provides the SAM readers and device configuration.
    Plugin paragonIdPlugin =
        smartCardService.registerPlugin(
            ParagonIDGen5xxPluginFactoryProvider.provideFactory(pcscReaders));

    // -------------------------------------------------------------------------
    // Step 2 – Initialize the Calypso card extension
    // -------------------------------------------------------------------------

    CalypsoExtensionService calypsoExtensionService = CalypsoExtensionService.getInstance();
    smartCardService.checkCardExtension(calypsoExtensionService);
    CalypsoCardApiFactory calypsoCardApiFactory =
        calypsoExtensionService.getCalypsoCardApiFactory();

    // -------------------------------------------------------------------------
    // Step 3 – Get the first available Gen5xx device and its readers
    // -------------------------------------------------------------------------

    Map<String, ParagonIDGen5xxDevice> devices =
        paragonIdPlugin.getExtension(ParagonIDGen5xxPlugin.class).getDevices();
    if (devices.isEmpty()) {
      throw new IllegalStateException("No Paragon ID Gen5xx device found.");
    }

    // The terminal name is the key that links the contactless reader (PC/SC plugin)
    // to the SAM readers and device configuration (Paragon ID plugin).
    String terminalName = devices.keySet().iterator().next();
    logger.info("Using device: {}", terminalName);

    // Configure the contactless reader from the standard PC/SC plugin.
    CardReader cardReader = pcscPlugin.findReader(terminalName);
    pcscPlugin
        .getReaderExtension(PcscReader.class, cardReader.getName())
        .setContactless(true)
        .setIsoProtocol(PcscReader.IsoProtocol.T1)
        .setSharingMode(PcscReader.SharingMode.SHARED);
    ((ConfigurableCardReader) cardReader)
        .activateProtocol(PcscCardCommunicationProtocol.ISO_14443_4.name(), ISO_CARD_PROTOCOL);

    // The SAM reader is provided by the Paragon ID plugin.
    CardReader samReader = paragonIdPlugin.getReader(terminalName + " SAM SLOT " + SAM_SLOT);

    // -------------------------------------------------------------------------
    // Step 4 – Select the SAM and prepare the symmetric crypto security setting
    // -------------------------------------------------------------------------

    LegacySam sam = selectSam(readerApiFactory, samReader);
    SymmetricCryptoSecuritySetting securitySetting =
        calypsoCardApiFactory.createSymmetricCryptoSecuritySetting(
            LegacySamExtensionService.getInstance()
                .getLegacySamApiFactory()
                .createSymmetricCryptoCardTransactionManagerFactory(samReader, sam));

    // -------------------------------------------------------------------------
    // Step 5 – Select the Calypso card and run the secure session
    // -------------------------------------------------------------------------

    if (!cardReader.isCardPresent()) {
      throw new IllegalStateException("No card is present in the contactless reader.");
    }

    CalypsoCard calypsoCard = selectCard(readerApiFactory, calypsoCardApiFactory, cardReader, AID);

    // Open a secure session, read the environment file, then close.
    calypsoCardApiFactory
        .createSecureRegularModeTransactionManager(cardReader, calypsoCard, securitySetting)
        .prepareOpenSecureSession(WriteAccessLevel.DEBIT)
        .prepareReadRecords(SFI_ENVIRONMENT_AND_HOLDER, 1, 1, RECORD_SIZE)
        .prepareCloseSecureSession()
        .processCommands(ChannelControl.CLOSE_AFTER);

    logger.info(
        "Secure session completed. SN: {}",
        HexUtil.toHex(calypsoCard.getApplicationSerialNumber()));
    logger.info(
        "File {} record 1: {}",
        SFI_ENVIRONMENT_AND_HOLDER,
        calypsoCard.getFileBySfi(SFI_ENVIRONMENT_AND_HOLDER));
  }

  /** Selects a SAM C1 on the given reader and returns the matched {@link LegacySam}. */
  private static LegacySam selectSam(ReaderApiFactory readerApiFactory, CardReader samReader) {
    CardSelectionManager selectionManager = readerApiFactory.createCardSelectionManager();
    IsoCardSelector samSelector =
        readerApiFactory
            .createIsoCardSelector()
            .filterByPowerOnData(
                LegacySamUtil.buildPowerOnDataFilter(LegacySam.ProductType.SAM_C1, null));
    selectionManager.prepareSelection(
        samSelector,
        LegacySamExtensionService.getInstance()
            .getLegacySamApiFactory()
            .createLegacySamSelectionExtension());
    CardSelectionResult result = selectionManager.processCardSelectionScenario(samReader);
    if (result.getActiveSmartCard() == null) {
      throw new IllegalStateException("SAM selection failed.");
    }
    return (LegacySam) result.getActiveSmartCard();
  }

  /**
   * Selects a Calypso card by AID on the given reader and returns the matched {@link CalypsoCard}.
   */
  private static CalypsoCard selectCard(
      ReaderApiFactory readerApiFactory,
      CalypsoCardApiFactory calypsoCardApiFactory,
      CardReader cardReader,
      String aid) {
    CardSelectionManager selectionManager = readerApiFactory.createCardSelectionManager();
    IsoCardSelector cardSelector = readerApiFactory.createIsoCardSelector().filterByDfName(aid);
    selectionManager.prepareSelection(
        cardSelector, calypsoCardApiFactory.createCalypsoCardSelectionExtension());
    CardSelectionResult result = selectionManager.processCardSelectionScenario(cardReader);
    if (result.getActiveSmartCard() == null) {
      throw new IllegalStateException("Card selection failed.");
    }
    return (CalypsoCard) result.getActiveSmartCard();
  }
}
