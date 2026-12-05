package com.example.catching_proxy;

import org.apache.catalina.webresources.Cache;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;
import java.util.stream.Stream;

@Service
public class CacheService {

  private final Path dir;

  public CacheService(@Value("${proxy.cache-dir}") String cacheDir) throws IOException {
    this.dir = Path.of(cacheDir);
    Files.createDirectories(dir);
    
  }

  public static String keyFor(String method, String url){
      try{
        byte[] hash = MessageDigest.getInstance("SHA-256").digest((method + " " + url).getBytes());
        return HexFormat.of().formatHex(hash);
      }catch(Exception e){
        throw new IllegalStateException(e);
      }
  }

  public Optional<CachedResponse> get(String key){
    Path file = dir.resolve(key + ".cache");
    if(!Files.exists(file)) return Optional.empty();

    try(ObjectInputStream in = new ObjectInputStream(Files.newInputStream(file))){
      return Optional.of((CachedResponse) in.readObject());
    }catch(Exception e){
      return Optional.empty();
    }
  }


  public void put(String key, CachedResponse response){
    Path tmp = null;
    try{
      tmp = Files.createTempFile(dir, "tmp", ".part");
      try(ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(tmp))){
        out.writeObject(response);
      }
      Files.move(tmp, dir.resolve(key + ".cache"), StandardCopyOption.REPLACE_EXISTING);
    }catch(IOException e){
      if(tmp != null){
        try{
          Files.deleteIfExists(tmp);
        }catch(IOException ignored){
          // Ignore cleanup errors
        }
      }
    }
  }


  public int clear() throws IOException{
    int count =0;
    try (Stream<Path> files = Files.list(dir)) {
            for (Path p : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".cache"))::iterator) {
                if (Files.deleteIfExists(p)) count++;
            }
        }
        return count;
  }
      }

