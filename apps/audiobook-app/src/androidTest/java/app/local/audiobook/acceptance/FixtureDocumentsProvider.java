package app.local.audiobook.acceptance;

import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract;
import android.provider.DocumentsProvider;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.IOException;

/** Test-APK-only SAF provider for original, synthetic audio assets. */
public final class FixtureDocumentsProvider extends DocumentsProvider {
    public static final String AUTHORITY = "app.local.audiobook.fixtures";
    public static final String ROOT = "test-audio";
    private static final String[] DOC_COLUMNS = {
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_FLAGS,
        DocumentsContract.Document.COLUMN_SIZE
    };
    private static final String[] ROOT_COLUMNS = {
        DocumentsContract.Root.COLUMN_ROOT_ID,
        DocumentsContract.Root.COLUMN_DOCUMENT_ID,
        DocumentsContract.Root.COLUMN_TITLE,
        DocumentsContract.Root.COLUMN_FLAGS,
        DocumentsContract.Root.COLUMN_MIME_TYPES
    };

    @Override public boolean onCreate() { return true; }
    private boolean hidden(String id) {
        return getContext().getSharedPreferences("fixtures", Context.MODE_PRIVATE).getBoolean("hidden:" + id, false);
    }
    private static String[] children(String id) {
        switch (id) {
            case ROOT: return new String[]{ "Atlas.mp3", "Voyage.m4a", "Récit" };
            case "Récit": return new String[]{ "Récit/01.mp3", "Récit/02.m4a", "Récit/03.mp3", "Récit/cover.txt", "Récit/subfolder" };
            case "Récit/subfolder": return new String[]{ "Récit/subfolder/04.mp3" };
            default: return new String[0];
        }
    }
    private static boolean directory(String id) {
        return ROOT.equals(id) || "Récit".equals(id) || "Récit/subfolder".equals(id);
    }
    private static void cell(MatrixCursor.RowBuilder row, MatrixCursor cursor, String column, Object value) {
        if (cursor.getColumnIndex(column) != -1) row.add(column, value);
    }
    @Override public Cursor queryRoots(String[] projection) {
        MatrixCursor cursor = new MatrixCursor(projection == null ? ROOT_COLUMNS : projection);
        MatrixCursor.RowBuilder row = cursor.newRow();
        cell(row, cursor, DocumentsContract.Root.COLUMN_ROOT_ID, ROOT);
        cell(row, cursor, DocumentsContract.Root.COLUMN_DOCUMENT_ID, ROOT);
        cell(row, cursor, DocumentsContract.Root.COLUMN_TITLE, "Audiobook fixtures");
        cell(row, cursor, DocumentsContract.Root.COLUMN_FLAGS,
            DocumentsContract.Root.FLAG_LOCAL_ONLY | DocumentsContract.Root.FLAG_SUPPORTS_CREATE | DocumentsContract.Root.FLAG_SUPPORTS_IS_CHILD);
        cell(row, cursor, DocumentsContract.Root.COLUMN_MIME_TYPES, "*/*");
        return cursor;
    }
    @Override public Cursor queryDocument(String documentId, String[] projection) throws FileNotFoundException {
        MatrixCursor cursor = new MatrixCursor(projection == null ? DOC_COLUMNS : projection);
        addDocument(cursor, documentId);
        return cursor;
    }
    @Override public Cursor queryChildDocuments(String parentDocumentId, String[] projection, String sortOrder) throws FileNotFoundException {
        MatrixCursor cursor = new MatrixCursor(projection == null ? DOC_COLUMNS : projection);
        for (String id : children(parentDocumentId)) if (!hidden(id)) addDocument(cursor, id);
        return cursor;
    }
    private void addDocument(MatrixCursor cursor, String id) throws FileNotFoundException {
        if (hidden(id)) throw new FileNotFoundException(id);
        String type = directory(id) ? DocumentsContract.Document.MIME_TYPE_DIR
            : id.endsWith(".mp3") ? "audio/mpeg" : id.endsWith(".m4a") ? "audio/mp4" : "text/plain";
        MatrixCursor.RowBuilder row = cursor.newRow();
        cell(row, cursor, DocumentsContract.Document.COLUMN_DOCUMENT_ID, id);
        cell(row, cursor, DocumentsContract.Document.COLUMN_DISPLAY_NAME, id.substring(id.lastIndexOf('/') + 1));
        cell(row, cursor, DocumentsContract.Document.COLUMN_MIME_TYPE, type);
        cell(row, cursor, DocumentsContract.Document.COLUMN_FLAGS,
            directory(id) ? DocumentsContract.Document.FLAG_DIR_SUPPORTS_CREATE : 0);
        cell(row, cursor, DocumentsContract.Document.COLUMN_SIZE, directory(id) ? 0 : null);
    }
    @Override public boolean isChildDocument(String parentDocumentId, String documentId) {
        for (String child : children(parentDocumentId)) {
            if (child.equals(documentId) || (directory(child) && isChildDocument(child, documentId))) return true;
        }
        return false;
    }
    @Override public ParcelFileDescriptor openDocument(String documentId, String mode, CancellationSignal signal) throws FileNotFoundException {
        if (directory(documentId) || hidden(documentId) || !"r".equals(mode)) throw new FileNotFoundException(documentId);
        File file = new File(getContext().getCacheDir(), "asset-" + documentId.replace('/', '-'));
        if (!file.isFile()) {
            try (InputStream input = getContext().getAssets().open(documentId); FileOutputStream output = new FileOutputStream(file)) {
                byte[] buffer = new byte[8192];
                int count;
                while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            } catch (IOException failure) {
                throw new FileNotFoundException("Fixture asset " + documentId + ": " + failure);
            }
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }
}
