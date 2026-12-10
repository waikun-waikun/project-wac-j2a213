
package com.study.j2a213.webportal.service;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

@Service
public class SettingService {

    /**
     * 指定フォルダー内から_ansが付いたファイルを抽出する
     */
    public List<Path> Setting(String rootPath) {

        Path root = Path.of(rootPath);

        List<Path> extractedFiles = new ArrayList<>();

        if (!Files.exists(root) || !Files.isDirectory(root)) {
            throw new IllegalArgumentException(
                "指定されたフォルダーが存在しません。"
            );
        }

        System.out.println("検査開始：" + root);

        try (Stream<Path> paths = Files.walk(root)) {

            paths.filter(Files::isRegularFile)
                .filter(this::isTarget)
                .forEach(path -> {
                    extractedFiles.add(path);
                    System.out.println("★抽出対象：" + path);
                });

        } catch (IOException e) {
            throw new RuntimeException(
                "フォルダー検査中にエラーが発生しました。", e
            );
        }

        System.out.println("抽出件数：" + extractedFiles.size());

        return extractedFiles;
    }

    /**
     * ファイル名の拡張子直前が_ansであるか判定
     */
    private boolean isTarget(Path path) {

        String name = path.getFileName().toString();

        return name.matches("(?i)^.+_ans\\.(java|py|sql)$");
    }
}
