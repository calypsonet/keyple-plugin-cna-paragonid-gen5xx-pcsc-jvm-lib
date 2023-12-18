# Introduction

The **Keyple Plugin Paragon ID GEN5XX PC/SC Java Library** is an add-on to allow an application using Keyple to interact
with **Paragon ID Gen5xx PC/SC** readers.

This documentation is confined to the description of the specific characteristics of this plugin. For generic
functionalities defined by the Keyple APIs, please refer to the online documentation available
at [https://keyple.org](https://keyple.org).

# Paragon ID Readers

**Paragon ID Gen5XXX series** readers are multiprotocol readers integrating an ISO/IEC 14443 contactless interface and 4
ISO/IEC 7816 contact interfaces corresponding to as many internal slots for hosting SAMs.

The reader operates in two modes: one serial (CDC) with a complete set of proprietary commands (document "ASK CSC -
GEN5XX COUPLER SOFTWARE INTERFACE"), the other USB (PC/SC) with the possibility of accessing CSC commands via the "
SCardControl" interface defined by the standard.

This plugin operates in the latter mode. If the reader is not configured for this mode, it is necessary to use the tool
provided by Paragon ID to change the mode.

## Prerequisites when running under Linux

On Linux Debian, the SCardControl function is not enabled by default. To enable it, you need to edit the CCID driver's
`Info.plist` file. Here's how to do it:

1. Open a terminal window.
2. Navigate to the directory where the CCID driver's Info.plist file is located. On Debian, this file is typically
   located at `/usr/local/lib/pcsc/drivers/ccid/Info.plist`.
3. Open the `Info.plist` file in a text editor.
4. Search for the line that starts with `EscapeCommandEnable`.
5. Change the value of `EscapeCommandEnable` to 1.
6. Save the `Info.plist` file.
7. Restart the computer for the changes to take effect.

Once you have completed these steps, SCardControl should be enabled and the plugin should be operational under Linux.

## Prerequisites when running the plugin under Microsoft Windows

The **Paragon ID Gen5XXX series** readers are using the MS WUDFUsbccidDriver.

When using the MS WUDFUsbccidDriver, a user-mode driver introduced in Windows 7, direct control of the smart card
reader (SCardControl) must be enabled on a per-reader basis. Each reader has its own USB serial number, and direct
control needs to be unequivocally enabled for this serial number. This can be done by modifying the Windows Registry
either using `regedit` or custom software.

### Instructions

1. Open the Windows Registry Editor by pressing `Win + R`, typing "regedit," and pressing Enter.

2. Navigate to the appropriate Registry key. For the Paragon ID reader, the key path would be:

```
HKEY_LOCAL_MACHINE
  SYSTEM
    CurrentControlSet
      Enum
        USB
          VID_1FD3&PID_CC1D
            xxxxxxxxxxxxxxxx
              Device Parameters
                WUDFUsbccidDriver
```

Replace "xxxxxxxxxxxxxxxx" with the serial number of the specific smart card reader you want to enable.

3. Under this key, create a new DWORD registry entry called `EscapeCommandEnable`

4. Set the value of "EscapeCommandEnabled" to 1 to enable direct control of the smart card reader.

5. After writing the value, unplug and plug the smart card reader again, or restart the computer, to allow the driver to
   take the new parameter into account.

Please exercise caution when modifying the Windows Registry, as errors can lead to system issues. It is recommended to
back up the Registry before making any changes and to perform these modifications only if you are confident in what you
are doing.

**Note:** The exact Registry path and USB serial number may vary depending on the specific reader model and/or on your
specific setup.

# Plugin specific features

This plugin is not observable, which means that the reader or readers to be used by the plugin must be connected to the
machine at the launch of the application.

When registering the plugin with the Keyple SmartCardService, the present PC/SC readers are enumerated and filtered by
their names. Readers whose name does not contain the string "GEN5XX" are ignored. Readers whose name contains the
string "GEN5XX" are subject to special treatment in that the plugin will create 5 Keyple CardReaders:

- 1 contactless reader,
- 4 contact readers corresponding to each of the SAM slots present.

The GEN5XX reader materializes as a single reader in the PC/SC sense and it is the contactless reader. This reader is
somewhat the "parent" of the contact readers created by the plugin.

The name of the contactless reader is that given by the PC/SC layer of the machine on which the plugin runs. It consists
of the concatenation of strings deduced from fields present in the USB CCID descriptor:

- manufacturer's name ("ASK-RFID"),
- product name and type ("GEN5XX CCID" or "CPL108 [Contactless ]" according to the platform),
- serial number (only under Linux).
- instance number (in case multiple readers of the same type are connected).

The formatting of the resulting string (brackets, separators, order of fields, etc) may vary from one platform to
another.

The name of the contact readers is formed by concatenating the name of the parent contactless reader (including its
instance number) and a suffix "SAM SLOT X" where "X" is the slot index ranging from 0 to 3.

Ultimately, when a single GEN5XX reader is connected, the names of the 5 readers are, for example:

- Under Windows:
    - "`ASK-RFID GEN5XX CCID 0`"
    - "`ASK-RFID GEN5XX CCID 0 SAM SLOT 0`"
    - "`ASK-RFID GEN5XX CCID 0 SAM SLOT 1`"
    - "`ASK-RFID GEN5XX CCID 0 SAM SLOT 2`"
    - "`ASK-RFID GEN5XX CCID 0 SAM SLOT 3`"

- Under Linux:
    - "`ASK-RFID CPL108 [Contactless ] (1122334455667788) 00 00`"
    - "`ASK-RFID CPL108 [Contactless ] (1122334455667788) 00 00 SAM SLOT 0`"
    - "`ASK-RFID CPL108 [Contactless ] (1122334455667788) 00 00 SAM SLOT 1`"
    - "`ASK-RFID CPL108 [Contactless ] (1122334455667788) 00 00 SAM SLOT 2`"
    - "`ASK-RFID CPL108 [Contactless ] (1122334455667788) 00 00 SAM SLOT 3`"

## Contactless reader specific features

The reader is observable, meaning that the application can register as an observer to be notified of card insertions and
removals. It is therefore recommended to implement this reader using the selection scheduling as defined by the Keyple
API.

The extension of the reader offers functionalities specific to this Paragon ID device. To access the contactless reader
extension, use a procedure of the type:

```
ParagonIDGen5xxContactlessReader readerExtension = plugin.getReaderExtension(ParagonIDGen5xxContactlessReader.class, cardReader.getName());
```

The specific functionalities are defined as follows:

### PC/SC Parameters

The `setSharingMode(...)` method is identical to the one implemented by the standard Keyple PC/SC plugin.

### Firmware Version

The `readFirmwareVersion()` method allows reading the version string in the format "GEN 
5XX CSC xx.yy<iii> Mmm jj yyy HH:MM:SS (C) ASK SAMs".

### CCID Serial Number

The `readCcidSerialNumber()` and `writeSerialNumber(byte[] serialNumber)` methods allow reading and writing the CCID
serial number of the reader (8 bytes). This number is not personalized by the manufacturer but is writable at any time.
This is the number that appears in the reader's name under Linux.

Under Windows, altering the CCID serial number can affect any modifications previously made to the Windows Registry
settings for the device (as outlined below). It's important to note that changes in the CCID serial number could
potentially invalidate or require adjustments to these settings.

### ECP Parameters

The `readVasupValue()` and `writeVasupValue(...)` methods allow reading and setting the content of the VASUP frames
defined by the ECP. The `readEcpProperties()` and `writeEcpProperties(...)` methods configure the ECP for protocols A
and B. 

These parameters can be stored in two ways in the reader: volatile (RAM type memory) or non-volatile (EEPROM type
memory). Volatile means they return to their previous value upon every RESET.

It is recommended to use the non-volatile type and thus rewrite them at every application launch to avoid a dependence 
on the reader's previous state.

## Contact readers specific features

This section outlines the specialized functionalities provided for contact readers by the plugin.

### Innovatron High Speed Protocol

The `enableInnovatronHSP()` method enables the Innovatron High Speed protocol. This protocol, when enabled and supported
by the SAM, is prioritized over the standard ISO protocol.

**Note 1:** This protocol is disabled by default.

**Note 2:** If the SAM does not support the Innovatron High Speed protocol, or if it is not enabled, the ISO protocol
will be used (T=0 or T=1).

### ISO/IEC 7816 T=1 Protocol

The `enableIso7816T1()` method enables the ISO/IEC 7816 T=1 protocol.

**Note:** The default mode for the reader is T=0.

### ISO/IEC PPS Speed Negotiation

The `setFiDiForPPSNegotiation(byte fiDi)` method sets the FI/DI value for Protocol and Parameter Selection (PPS)
negotiation.

This configuration is vital for optimizing communication protocols between the reader and smart cards. The default value
is 0x96. For a detailed understanding, refer to the ISO/IEC 7816 standard that defines the PPS protocol.

## Basic Implementation Example

```
// Register the Paragon ID Gen5xx plugin
Plugin plugin =
        SmartCardServiceProvider.getService().registerPlugin(ParagonIDGen5xxPluginFactoryProvider.getFactory());

// Find the contactless card reader
CardReader cardReader = null;
for (String readerName : plugin.getReaderNames()) {
  logger.info("Found reader: {}", readerName);
  // The name of the contactless reader does not contain the word "SAM".
  if (!readerName.contains("SAM")) {
    cardReader = plugin.getReader(readerName);
  }
}

// Retrieve the contactless reader extension
ParagonIDGen5xxContactlessReader readerExtension =
    plugin.getReaderExtension(ParagonIDGen5xxContactlessReader.class, contactlessCardReader.getName());

// Read firmware version
String firmwareVersion = readerExtension.readFirmwareVersion();

// Retrieve the SAM reader 0
CardReader samReader0 = plugin.getReader(cardReader.getName() + " SAM SLOT 0");
```

The principles outlined below also apply to other settings specific to contactless and contact readers.

## About the source code

The code is built with **Gradle** and is compliant with **Java 1.8** in order to address a wide range of applications.