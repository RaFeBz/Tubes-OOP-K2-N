package nangorblast.view;

import nangorblast.mapmaker.MapEditor;

/**
 * Tampilan dan input teks untuk Map Maker (B03). Dipisah dari GameView supaya GameView tidak
 * bertambah method yang harus ditiru SwingView (prinsip ISP). CliView mengimplementasikannya
 * untuk terminal, dan SwingView bisa mengimplementasikannya dengan kotak teks kalau B01 jadi.
 */
public interface MapMakerView {

    /**
     * Menggambar editor: layout dengan nomor kolom dan baris, daftar hidden power-up, status jumlah spawn,
     * petunjuk perintah, lalu message (boleh kosong). editor hanya dibaca, tidak diubah.
     * editor null diabaikan.
     */
    void showEditor(MapEditor editor, String status, String message);

    /**
     * Menampilkan prompt lalu membaca satu baris teks dari pemain sampai Enter.
     * Mengembalikan null kalau input sudah ditutup (tidak ada yang bisa dibaca lagi).
     *
     * @throws InterruptedException kalau thread di-interrupt saat menunggu
     */
    String readLine(String prompt) throws InterruptedException;
}