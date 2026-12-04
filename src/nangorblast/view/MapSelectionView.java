package nangorblast.view;

import java.util.List;

/**
 * Tampilan dan input teks untuk memilih map sebelum game dimulai (B03). Dipisah dari GameView supaya
 * GameView tidak bertambah method yang harus ditiru SwingView. CliView mengimplementasikannya untuk terminal.
 * readLine sama dengan MapMakerView.readLine, jadi satu method di CliView memenuhi kedua interface.
 */
public interface MapSelectionView {

    /**
     * Membersihkan layar lalu menampilkan daftar map bernomor (mulai dari 1), pilihan 0 untuk kembali ke menu,
     * dan message (boleh kosong). mapNames null diabaikan.
     */
    void showMapSelection(List<String> mapNames, String message);

    /**
     * Menampilkan prompt lalu membaca satu baris teks sampai Enter.
     * Mengembalikan null kalau input sudah ditutup.
     *
     * @throws InterruptedException kalau thread di-interrupt saat menunggu
     */
    String readLine(String prompt) throws InterruptedException;
}