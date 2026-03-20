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

import java.io.IOException;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.eclipse.keyple.core.plugin.AutonomousObservablePluginApi;
import org.eclipse.keyple.core.plugin.spi.AutonomousObservablePluginSpi;
import org.eclipse.keyple.core.plugin.spi.reader.ReaderSpi;
import org.eclipse.keyple.plugin.pcsc.PcscReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class ParagonIDGen5xxPluginAdapter implements ParagonIDGen5xxPlugin, AutonomousObservablePluginSpi {

  private static final Logger logger = LoggerFactory.getLogger(ParagonIDGen5xxPluginAdapter.class);
  private static final String PARAGON_ID_GEN_5_XX_READER_IDENTIFIER = "GEN5XX";

  private final Collection<PcscReader> initialPcscReaders;
  private final Map<String, Set<ReaderSpi>> deviceNameToSamReadersMap = new HashMap<>();
  private final Map<String, ParagonIDGen5xxDevice> deviceNameToDeviceMap = new HashMap<>();

  private AutonomousObservablePluginApi autonomousObservablePluginApi;

  ParagonIDGen5xxPluginAdapter(Collection<PcscReader> pcscReaders) {
    this.initialPcscReaders = pcscReaders;
  }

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
   * @since 2.0.0
   * @deprecated Use {@link #setCallback(AutonomousObservablePluginApi)} instead.
   */
  @Deprecated
  @Override
  public void connect(AutonomousObservablePluginApi autonomousObservablePluginApi) {
    setCallback(autonomousObservablePluginApi);
  }

  /**
   * {@inheritDoc}
   *
   * @since 2.0.0
   */
  @Override
  public void setCallback(AutonomousObservablePluginApi callback) {
    this.autonomousObservablePluginApi = callback;
  }

  /**
   * {@inheritDoc}
   *
   * <p>Called once by Keyple during plugin registration to discover the initial set of SAM readers.
   *
   * @since 1.0.0
   */
  @Override
  public Set<ReaderSpi> searchAvailableReaders() {
    for (PcscReader pcscReader : initialPcscReaders) {
      processPcscReader(pcscReader);
    }
    return deviceNameToSamReadersMap.values().stream()
        .flatMap(Set::stream)
        .collect(Collectors.toSet());
  }

  /**
   * {@inheritDoc}
   *
   * @since 2.0.0
   */
  @Override
  public void refresh(Collection<PcscReader> pcscReaders) {

    // Index the new reader list by device name for O(1) lookup.
    Map<String, PcscReader> deviceNameToPcscReaderMap = new HashMap<>();
    for (PcscReader r : pcscReaders) {
      deviceNameToPcscReaderMap.put(((ReaderSpi) r).getName(), r);
    }

    Set<String> existingDeviceNames = deviceNameToDeviceMap.keySet();
    Set<String> newDeviceNames = deviceNameToPcscReaderMap.keySet();

    // Devices present before but absent now -> their SAM readers must be removed.
    Set<String> deviceNamesToBeRemoved = new HashSet<>(existingDeviceNames);
    deviceNamesToBeRemoved.removeAll(newDeviceNames);

    // Devices absent before but present now -> their SAM readers must be added.
    Set<String> deviceNamesToBeAdded = new HashSet<>(newDeviceNames);
    deviceNamesToBeAdded.removeAll(existingDeviceNames);

    // Devices present both before and now -> nothing to do, their SAM readers are preserved.

    // Remove SAM readers for disconnected devices.
    if (!deviceNamesToBeRemoved.isEmpty()) {
      Set<String> samReaderNamesToBeRemoved = new HashSet<>();
      for (String deviceName : deviceNamesToBeRemoved) {
        Set<ReaderSpi> samReadersToBeRemoved = deviceNameToSamReadersMap.remove(deviceName);
        if (samReadersToBeRemoved != null) {
          for (ReaderSpi samReader : samReadersToBeRemoved) {
            samReaderNamesToBeRemoved.add(samReader.getName());
          }
        }
        deviceNameToDeviceMap.remove(deviceName);
      }
      if (!samReaderNamesToBeRemoved.isEmpty()) {
        logger.info(
            "Removing SAM readers for disconnected devices [samReaderNames={}]",
            samReaderNamesToBeRemoved);
        autonomousObservablePluginApi.onReaderDisconnected(samReaderNamesToBeRemoved);
      }
    }

    // Add SAM readers for newly connected devices.
    if (!deviceNamesToBeAdded.isEmpty()) {
      Set<ReaderSpi> samReadersToBeAdded = new HashSet<>();
      for (String deviceName : deviceNamesToBeAdded) {
        Set<ReaderSpi> deviceSamReaders =
            processPcscReader(deviceNameToPcscReaderMap.get(deviceName));
        if (deviceSamReaders != null) {
          samReadersToBeAdded.addAll(deviceSamReaders);
        }
      }
      if (!samReadersToBeAdded.isEmpty()) {
        logger.info(
            "Adding SAM readers for newly connected devices [samReaderNames={}]",
            samReadersToBeAdded.stream().map(ReaderSpi::getName).collect(Collectors.toList()));
        autonomousObservablePluginApi.onReaderConnected(samReadersToBeAdded);
      }
    }
  }

  /**
   * Processes a single PC/SC reader: validates it as a Gen5xx device and, if valid, creates and
   * registers its 4 SAM readers.
   *
   * @param pcscReader The PC/SC reader to process.
   * @return The set of 4 SAM {@link ReaderSpi} instances, or {@code null} if the reader is not a
   *     compliant Gen5xx device.
   */
  private Set<ReaderSpi> processPcscReader(PcscReader pcscReader) {

    // Init device
    ParagonIDGen5xxDeviceAdapter device = new ParagonIDGen5xxDeviceAdapter(pcscReader);
    String firmwareVersion;
    try {
      firmwareVersion = device.readFirmwareVersion();
    } catch (IOException e) {
      if (logger.isDebugEnabled()) {
        logger.debug(
            "Failed to read device firmware version. Skip non compliant device [reader={}, reason={}]",
            device.getName(),
            e.getMessage());
      }
      return null;
    }
    if (!firmwareVersion.toUpperCase().contains(PARAGON_ID_GEN_5_XX_READER_IDENTIFIER)) {
      logger.error(
          "Device firmware version does not match the expected version. Skip non compliant device [reader={}, readerFirmwareVersion={}, expectedFirmwareVersionRegex={}]",
          device.getName(),
          firmwareVersion,
          PARAGON_ID_GEN_5_XX_READER_IDENTIFIER);
      return null;
    }
    deviceNameToDeviceMap.put(device.getName(), device);
    logger.info(
        "Compliant device added [reader={}, firmwareVersion={}]",
        device.getName(),
        firmwareVersion);

    // Update SAM readers for this device
    Set<ReaderSpi> deviceSamReaders = new HashSet<>();
    for (byte i = 1; i <= 4; i++) {
      deviceSamReaders.add(
          new ParagonIDGen5xxSamReaderAdapter(
              i, device.getName(), device.getFirmwareCommandSender()));
    }
    deviceNameToSamReadersMap.put(device.getName(), deviceSamReaders);
    return deviceSamReaders;
  }

  /**
   * {@inheritDoc}
   *
   * @since 2.0.0
   */
  @Override
  public Map<String, ParagonIDGen5xxDevice> getDevices() {
    return Collections.unmodifiableMap(deviceNameToDeviceMap);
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
