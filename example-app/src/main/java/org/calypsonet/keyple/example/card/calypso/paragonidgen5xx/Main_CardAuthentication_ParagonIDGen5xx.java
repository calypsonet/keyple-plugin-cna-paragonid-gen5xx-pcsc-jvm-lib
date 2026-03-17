/* **************************************************************************************
 * Copyright (c) 2025 Calypso Networks Association https://www.calypsonet.org/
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

  private static Plugin pcscPlugin;
  private static Plugin paragonIdPlugin;
  private static CardReader cardReader;
  private static CardReader samReader;
  private static ReaderApiFactory readerApiFactory;
  private static CalypsoCardApiFactory calypsoCardApiFactory;
  private static SymmetricCryptoSecuritySetting symmetricCryptoSecuritySetting;

  public static void main(String[] args) {
    logger.info(
        "= Calypso card authentication with a single Paragon ID Gen5xx reader ================");

    initKeypleService();
    initCalypsoCardExtensionService();
    initReaders();
    initSecuritySetting();

    if (!cardReader.isCardPresent()) {
      throw new IllegalStateException("No card is present in the contactless reader.");
    }

    // Select the Calypso card by its AID.
    CalypsoCard calypsoCard = selectCard(cardReader, AID);

    // Perform the secure session: open → read environment file → close.
    calypsoCardApiFactory
        .createSecureRegularModeTransactionManager(
            cardReader, calypsoCard, symmetricCryptoSecuritySetting)
        .prepareOpenSecureSession(WriteAccessLevel.DEBIT)
        .prepareReadRecords(SFI_ENVIRONMENT_AND_HOLDER, 1, 1, RECORD_SIZE)
        .prepareCloseSecureSession()
        .processCommands(ChannelControl.CLOSE_AFTER);

    logger.info(
        "Secure session completed. SN: {}",
        HexUtil.toHex(calypsoCard.getApplicationSerialNumber()));
    logger.info(
        "File {:02X} record 1: {}",
        SFI_ENVIRONMENT_AND_HOLDER,
        calypsoCard.getFileBySfi(SFI_ENVIRONMENT_AND_HOLDER));
  }

  private static void initKeypleService() {
    SmartCardService smartCardService = SmartCardServiceProvider.getService();
    readerApiFactory = smartCardService.getReaderApiFactory();
    pcscPlugin = smartCardService.registerPlugin(PcscPluginFactoryBuilder.builder().build());

    List<PcscReader> pcscReaders = new ArrayList<>();
    for (String readerName : pcscPlugin.getReaderNames()) {
      pcscReaders.add(pcscPlugin.getReaderExtension(PcscReader.class, readerName));
    }
    paragonIdPlugin =
        smartCardService.registerPlugin(
            ParagonIDGen5xxPluginFactoryProvider.provideFactory(pcscReaders));
  }

  private static void initCalypsoCardExtensionService() {
    CalypsoExtensionService calypsoExtensionService = CalypsoExtensionService.getInstance();
    SmartCardServiceProvider.getService().checkCardExtension(calypsoExtensionService);
    calypsoCardApiFactory = calypsoExtensionService.getCalypsoCardApiFactory();
  }

  private static void initReaders() {
    ParagonIDGen5xxPlugin paragonIdPluginExt =
        paragonIdPlugin.getExtension(ParagonIDGen5xxPlugin.class);
    Map<String, ParagonIDGen5xxDevice> devices = paragonIdPluginExt.getDevices();

    if (devices.isEmpty()) throw new IllegalStateException("No Paragon ID Gen5xx device found.");

    String terminalName = devices.keySet().iterator().next();
    cardReader =
        getReader(
            pcscPlugin,
            terminalName,
            true,
            PcscReader.IsoProtocol.T1,
            PcscReader.SharingMode.SHARED,
            PcscCardCommunicationProtocol.ISO_14443_4.name(),
            ISO_CARD_PROTOCOL);

    String samReaderName = terminalName + " SAM SLOT " + SAM_SLOT;
    samReader = paragonIdPlugin.getReader(samReaderName);
  }

  private static CardReader getReader(
      Plugin plugin,
      String terminalName,
      boolean isContactless,
      PcscReader.IsoProtocol isoProtocol,
      PcscReader.SharingMode sharingMode,
      String physicalProtocolName,
      String logicalProtocolName) {
    CardReader reader = plugin.findReader(terminalName);
    plugin
        .getReaderExtension(PcscReader.class, reader.getName())
        .setContactless(isContactless)
        .setIsoProtocol(isoProtocol)
        .setSharingMode(sharingMode);
    ((ConfigurableCardReader) reader).activateProtocol(physicalProtocolName, logicalProtocolName);
    return reader;
  }

  private static void initSecuritySetting() {
    LegacySam sam = selectSam(samReader);
    symmetricCryptoSecuritySetting =
        calypsoCardApiFactory.createSymmetricCryptoSecuritySetting(
            LegacySamExtensionService.getInstance()
                .getLegacySamApiFactory()
                .createSymmetricCryptoCardTransactionManagerFactory(samReader, sam));
  }

  private static LegacySam selectSam(CardReader reader) {
    CardSelectionManager samSelectionManager = readerApiFactory.createCardSelectionManager();
    IsoCardSelector samSelector =
        readerApiFactory
            .createIsoCardSelector()
            .filterByPowerOnData(
                LegacySamUtil.buildPowerOnDataFilter(LegacySam.ProductType.SAM_C1, null));
    samSelectionManager.prepareSelection(
        samSelector,
        LegacySamExtensionService.getInstance()
            .getLegacySamApiFactory()
            .createLegacySamSelectionExtension());
    CardSelectionResult result = samSelectionManager.processCardSelectionScenario(reader);
    if (result.getActiveSmartCard() == null)
      throw new IllegalStateException("SAM selection failed.");
    return (LegacySam) result.getActiveSmartCard();
  }

  private static CalypsoCard selectCard(CardReader reader, String aid) {
    CardSelectionManager cardSelectionManager = readerApiFactory.createCardSelectionManager();
    IsoCardSelector cardSelector = readerApiFactory.createIsoCardSelector().filterByDfName(aid);
    cardSelectionManager.prepareSelection(
        cardSelector, calypsoCardApiFactory.createCalypsoCardSelectionExtension());
    CardSelectionResult result = cardSelectionManager.processCardSelectionScenario(reader);
    if (result.getActiveSmartCard() == null)
      throw new IllegalStateException("Card selection failed.");
    return (CalypsoCard) result.getActiveSmartCard();
  }
}
