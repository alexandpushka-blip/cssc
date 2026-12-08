package com.ferra13671.gltextureutils.loader;

import com.ferra13671.gltextureutils.PathMode;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "1.6.3")
public record FileEntry(String path, PathMode pathMode) {
}
