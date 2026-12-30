package com.gym.mobile

import android.os.Bundle
import io.flutter.embedding.android.FlutterActivity
import java.io.File

class MainActivity : FlutterActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Thư viện camera ghi ảnh khuôn mặt ra đây trước khi ứng dụng đọc rồi xóa. Lần trước ứng dụng bị tắt giữa hai
        // bước đó thì ảnh còn sót lại.
        cacheDir.listFiles { file -> file.name.startsWith("CAP") && file.name.endsWith(".jpg") }?.forEach(File::delete)
    }
}
