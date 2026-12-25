package br.com.korvil.kl.telinha;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/** Entrega o APK de atualização baixado para o instalador do Android. */
public class ArquivosProvider extends ContentProvider {
    @Override public boolean onCreate() { return true; }

    private File arquivo(Uri uri) {
        String caminho = uri.getQueryParameter("caminho"); // V77 espelho: abrir arquivo do celular
        if (caminho != null && !caminho.isEmpty()) return new File(caminho);
        String nome = uri.getLastPathSegment();
        if (nome == null || !nome.equals("korvil-atualizacao.apk")) return null;
        return new File(getContext().getCacheDir(), nome);
    }

    @Override
    public Cursor query(Uri uri, String[] proj, String sel, String[] args, String ordem) {
        File f = arquivo(uri);
        MatrixCursor c = new MatrixCursor(new String[]{
                OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
        if (f != null && f.exists()) c.addRow(new Object[]{f.getName(), f.length()});
        return c;
    }

    @Override public String getType(Uri uri) {
        String c=uri.getQueryParameter("caminho"); if(c!=null){String mt=android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(android.webkit.MimeTypeMap.getFileExtensionFromUrl(c).toLowerCase(java.util.Locale.ROOT)); return mt==null?"*/*":mt;} return "application/vnd.android.package-archive";
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String modo) throws FileNotFoundException {
        File f = arquivo(uri);
        if (f == null || !f.exists()) throw new FileNotFoundException();
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public Uri insert(Uri uri, ContentValues v) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
