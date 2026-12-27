package ui.common;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Runs slow work (service / database calls) OFF the Event Dispatch Thread with a
 * SwingWorker, so the window never freezes. Shows a wait cursor while working and
 * routes any back-end exception to {@link Dialogs#error(Component, Exception)}.
 *
 * <pre>
 *   Async.run(this, () -> saleService.completeSale(...), sale -> ReceiptDialog.show(this, sale));
 * </pre>
 * Owner: FE Dev 1 (shared, FE Dev 2 uses it too).
 */
public final class Async {

    private Async() { }

    public static <T> void run(Component parent, Callable<T> work, Consumer<T> onDone) {
        run(parent, work, onDone, () -> { });
    }

    /**
     * @param always runs first on success AND on failure, e.g. to enable a button again
     */
    public static <T> void run(Component parent, Callable<T> work, Consumer<T> onDone, Runnable always) {
        Window w = SwingUtilities.getWindowAncestor(parent);
        if (w != null) w.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return work.call(); }
            @Override protected void done() {
                if (w != null) w.setCursor(Cursor.getDefaultCursor());
                always.run();
                try {
                    onDone.accept(get());
                } catch (ExecutionException ex) {
                    Throwable c = ex.getCause();
                    Dialogs.error(parent, c instanceof Exception ? (Exception) c : new Exception(c));
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }
}
