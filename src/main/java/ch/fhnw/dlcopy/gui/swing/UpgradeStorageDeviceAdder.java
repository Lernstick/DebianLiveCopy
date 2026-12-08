package ch.fhnw.dlcopy.gui.swing;

import ch.fhnw.dlcopy.DLCopy;
import ch.fhnw.dlcopy.SystemSource;
import ch.fhnw.util.Partition;
import ch.fhnw.util.StorageDevice;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.DefaultListModel;
import javax.swing.JList;
import org.freedesktop.dbus.exceptions.DBusException;

/**
 * parses udisks output paths and adds the corresponding storage devices to the
 * upgrade list
 *
 * @author Ronny Standtke <ronny.standtke@gmx.net>
 */
public class UpgradeStorageDeviceAdder extends StorageDeviceAdder {

    private static final Logger LOGGER
            = Logger.getLogger(UpgradeStorageDeviceAdder.class.getName());
    private final SystemSource source;
    private final List<String> dataPartitionPasswords;

    /**
     * creates a new UpgradeStorageDeviceAdder
     *
     * @param source the system source
     * @param addedPath the added udisks path
     * @param showHardDisks if true, paths to hard disks are processed,
     * otherwise ignored
     * @param dialogHandler the dialog handler for updating storage device lists
     * @param listModel the ListModel of the storage devices JList
     * @param list the storage devices JList
     * @param swingGUI the DLCopySwingGUI
     * @param lock the lock to aquire before adding the device to the listModel
     * @param dataPartitionPasswords the manually entered passwords for the
     * encrypted data partitions of the storage devices
     */
    public UpgradeStorageDeviceAdder(SystemSource source,
            String addedPath, boolean showHardDisks,
            StorageDeviceListUpdateDialogHandler dialogHandler,
            DefaultListModel<StorageDevice> listModel,
            JList<StorageDevice> list, DLCopySwingGUI swingGUI, Lock lock,
            List<String> dataPartitionPasswords) {

        super(addedPath, showHardDisks, dialogHandler,
                listModel, list, swingGUI, lock);

        this.source = source;
        this.dataPartitionPasswords = dataPartitionPasswords;
    }

    @Override
    public void initDevice() {
        try {
            TimeUnit.SECONDS.sleep(7);

            // this method tries to decrypt an encrypted data partition with
            // the default password and then with the entered passwords before
            // the actual upgrade-variant analysis
            addedDevice.getSystemUpgradeVariant(
                    DLCopy.getEnlargedSystemSize(source.getSystemSize()),
                    dataPartitionPasswords);
            Partition dataPartition = addedDevice.getDataPartition();
            addedDevice.getPartitions().forEach((partition) -> {
                try {
                    // the password-aware variant tries to decrypt a closed
                    // LUKS partition first (with the default password and
                    // then with the entered passwords) before the space
                    // calculation
                    if (partition == dataPartition
                            || partition.isPersistencePartition()) {
                        partition.getUsedSpace(dataPartitionPasswords, true);
                    } else {
                        partition.getUsedSpace(dataPartitionPasswords, false);
                    }
                } catch (Exception ignored) {
                }
            });
        } catch (DBusException | IOException | InterruptedException ex) {
            LOGGER.log(Level.SEVERE, "", ex);
        }
    }

    @Override
    public void updateGUI() {
        swingGUI.upgradeStorageDeviceListChanged();
    }
}
