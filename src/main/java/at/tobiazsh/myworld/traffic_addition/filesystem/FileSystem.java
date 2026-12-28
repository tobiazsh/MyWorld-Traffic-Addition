package at.tobiazsh.myworld.traffic_addition.filesystem;


/*
 * @created 05/10/2024 (DD/MM/YYYY) - 00:06
 * @project MyWorld Traffic Addition
 * @author Tobias
 */


import at.tobiazsh.myworld.traffic_addition.MyWorldTrafficAddition;
import at.tobiazsh.myworld.traffic_addition.utils.PathUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.BufferedInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

public class FileSystem {

	/**
	 * Non-recursively list the contents of the specified folder
	 *
	 * @param path Path to the resource
	 * @param fromResource Should the path be retrieved from the client resource? If this value is false, please provide the absolute path.
	 *
	 * @return Folder containing only the direct contents of the specified path
	 *
	 * @throws IOException Is thrown when an I/O error occurs while crawling the directory structure from the specified path or when an I/O error occurs while creating the file system
	 * @throws URISyntaxException Is thrown when an error occurs while creating the URI from the specified path
	 */
	public static Folder listAll(String path, boolean fromResource) throws IOException, URISyntaxException {
		URL url;

		if (fromResource) {
			// Retrieve the resource URL and handle missing resource
			url = MyWorldTrafficAddition.class.getResource(path);
		} else {
			Path p = Path.of(path);
			url = p.toUri().toURL();
		}

		if (url == null) {
			throw new IllegalArgumentException("Error: Specified path not found - " + path);
		}

		URI uri = url.toURI();
		Folder rootDir = null;

		try (CustomFileSystem ignored = initializeFileSystem(uri)) {
			Path newPath = Paths.get(uri);
			String folderName = newPath.getFileName() != null ? newPath.getFileName().toString() : newPath.toString();
			rootDir = new Folder(folderName, path, fromResource);

			// Populate the directory structure non-recursively
			try (DirectoryStream<Path> directoryStream = Files.newDirectoryStream(newPath)) {
				for (Path entry : directoryStream) {
					String entryPath = path + entry.getFileName();
					String fileName = entry.getFileName().toString();

					if (Files.isDirectory(entry)) {
						entryPath = entryPath.concat("/");
						rootDir.addContent(new Folder(fileName, entryPath, fromResource));
					} else {
						rootDir.addContent(new File(fileName, entryPath, fromResource).evaluateFileType());
					}
				}
			}
		} catch (Exception e) {
			// Handle or log the exception
            MyWorldTrafficAddition.LOGGER.error("Failed to list contents of path: {}", path, e);
		}

		return rootDir;
	}

	/**
	 * List all folders in the specified path (non-recursively)
	 * @param path The path to the directory
	 * @param fromResource Should the path be retrieved from the client resource? If this value is false, please provide the absolute path.
	 * @return Folder with the content from that directory
	 * @throws IOException Is thrown when an I/O error occurs while crawling the directory structure from the specified path or when an I/O error occurs while creating the file system
	 * @throws URISyntaxException Is thrown when an error occurs while creating the URI from the specified path
	 */
	public static Folder listFolders(String path, boolean fromResource) throws IOException, URISyntaxException {
		return listAll(path, fromResource).removeFiles();
	}

	/**
	 * List all files in the specified path (non-recursively)
	 * @param path Path to the directory
	 * @param fromResource Should the path be retrieved from the client resource? If this value is false, please provide the absolute path.
	 * @return Folder with the content from that directory
	 * @throws IOException Is thrown when an I/O error occurs while crawling the directory structure from the specified path or when an I/O error occurs while creating the file system
	 * @throws URISyntaxException Is thrown when an error occurs while creating the URI from the specified path
	 */
	public static Folder listFiles(String path, boolean fromResource) throws IOException, URISyntaxException {
		return listAll(path, fromResource).removeFoldersCurrentDir();
	}

	/**
	 * List all folders in the specified path
	 * @param path Path to the resource
	 * @return Folder
	 * @throws IOException Is thrown when an I/O error occurs while crawling the directory structure from the specified path or when an I/O error occurs while creating the file system
	 * @throws URISyntaxException Is thrown when an error occurs while creating the URI from the specified path
	 */
	public static Folder listFoldersRecursive(String path, boolean fromResource) throws IOException, URISyntaxException {
		Folder folder = crawlDirectory(path, fromResource);
		if (folder == null) return null; // If there aren't any folders in the currentFolder, return null to avoid NullPointerException
		return folder.removeFiles();
	}

	/**
	 * List all files in the specified path recursively
	 * @param path Path to the resource.
	 * @param fromResource Should the path be retrieved from the client resource? If this value is false, please provide the absolute path.
	 * @return Folder or null if there aren't any files in the current folder
	 * @throws IOException Is thrown when an I/O error occurs while crawling the directory structure from the specified path or when an I/O error occurs while creating the file system
	 * @throws URISyntaxException Is thrown when an error occurs while creating the URI from the specified path
	 */
	public static Folder listFilesRecursive(String path, boolean fromResource) throws IOException, URISyntaxException {
		Folder folder = crawlDirectory(path, fromResource);
		if (folder == null) return null; // If there aren't any files in the currentFolder, return null to avoid NullPointerException
		return folder.concentrateFiles();
	}

	/**
	 * List all files and folders in the specified path
	 * @param path Path to the resource.
	 * @param fromResource Should the path be retrieved from the client resource? If this value is false, please provide the absolute path.
	 * @return Folder
	 * @throws IOException Is thrown when an I/O error occurs while crawling the directory structure from the specified path or when an I/O error occurs while creating the file system
	 * @throws URISyntaxException Is thrown when an error occurs while creating the URI from the specified path
	 */
	public static Folder listAllRecursive(String path, boolean fromResource) throws IOException, URISyntaxException {
		return crawlDirectory(path, fromResource);
	}

	/**
	 * Crawl the directory structure from the specified path
	 * @param path Path to the resource
	 * @param fromResource Should the path be retrieved from the client resource? If this value is false, please provide the absolute path.
	 * @return Folder
	 * @throws URISyntaxException Is thrown when an error occurs while creating the URI from the specified path
	 */

	private static Folder crawlDirectory(String path, boolean fromResource) throws URISyntaxException, MalformedURLException {
		URL url;

		if (fromResource) {
			// Retrieve the resource URL and handle missing resource
			url = MyWorldTrafficAddition.class.getResource(path);
		} else {
			url = Path.of(path).toUri().toURL();
		}

		if (url == null) {
			throw new IllegalArgumentException("Error: Specified path not found - " + path);
		}

		URI uri = url.toURI();
		Folder rootDir = null;

		try (CustomFileSystem ignored = initializeFileSystem(uri)) {
			Path newPath = Paths.get(uri);
			rootDir = new Folder(newPath.getFileName().toString(), path, fromResource);

			// Populate the directory structure
			populateDirectory(rootDir, newPath);
		} catch (Exception e) {
			// Handle or log the exception
			MyWorldTrafficAddition.LOGGER.error("Failed to crawl directory: {}", path, e);
		}

		return rootDir;
	}

	/**
	 * Initialize the file system for JAR resources
	 * @param uri URI of the resource
	 * @return java.nio.file.FileSystem
	 * @throws IOException Is thrown when an I/O error occurs while creating the file system
	 */

	private static CustomFileSystem initializeFileSystem(URI uri) throws IOException {
		String uriStr = uri.toString();
		String fileSystemPath = uriStr.split("!")[0];

		if ("jar".equals(uri.getScheme())) {
			try {
				return new CustomFileSystem((FileSystems.getFileSystem(URI.create(fileSystemPath))), false); // Not closing the filesystem avoid a ClosedFileSystemException in Minecraft
			} catch (FileSystemNotFoundException e) {
				return new CustomFileSystem(FileSystems.newFileSystem(URI.create(fileSystemPath), new java.util.HashMap<>()), true); // But it should close it when it is opened just for this. Kinda like borrowing the value lol
			}
		}
		return null; // No file system needed for non-JAR resources
	}

	/**
	 * Populate the directory structure from the specified path in resources
	 * @param rootDir Original directory
	 * @param resourcePath Path to the resource
	 * @throws IOException IOException is thrown when an I/O error occurs while crawling the directory structure from the specified path or when an I/O error occurs while creating the file system.
	 * @throws URISyntaxException URISyntaxException is thrown when an error occurs while creating the URI from the specified path.
	 */

	private static void populateDirectory(Folder rootDir, Path resourcePath) throws IOException, URISyntaxException {
		try (DirectoryStream<Path> directoryStream = Files.newDirectoryStream(resourcePath)) {
			for (Path entry : directoryStream) {
				String fileName = entry.getFileName().toString();
				Path resolved = Path.of(rootDir.path, fileName);
				String entryPath = PathUtils.windowsToUnixPath(resolved.toString());

				if (Files.isDirectory(entry)) {
					entryPath = entryPath.concat("/");

					// Recursively crawl the subdirectory with its full path
					Folder subDir = crawlDirectory(entryPath, true);
					rootDir.addContent(subDir);
				} else {
					rootDir.addContent(new File(fileName, entryPath, true).evaluateFileType());
				}
			}
		}
	}

	public static class CustomFileSystem implements AutoCloseable {
		public java.nio.file.FileSystem filesystem;
		public boolean shouldClose;

		public CustomFileSystem(java.nio.file.FileSystem fs, boolean shouldClose) {
			this.shouldClose = shouldClose;
			this.filesystem = fs;
		}

		@Override
		public void close() throws Exception {
			if (shouldClose && filesystem.isOpen()) {
				filesystem.close();
			}
		}
	}

	abstract public static class DirectoryElement implements Cloneable {
		public final String path;
		public final String name;
        public final boolean isResource;

		public DirectoryElement(String name, String path, boolean isResource) {
			this.path = path;
			this.name = name;
            this.isResource = isResource;
		}

		/**
		 * Check if the element is a currentFolder
		 * @return boolean
		 */
		public boolean isFolder() {
			return this instanceof Folder;
		}

		/**
		 * Check if the element is a file
		 * @return boolean
		 */
		public boolean isFile() {
			return this instanceof File;
		}

        /**
         * Check if the element is a resource (from within the JAR)
         * @return boolean
         */
        public boolean isResource() {
            return this.isResource;
        }

		/**
		 * Checks if the element exists in the filesystem
		 * If it does exist as a file, but the type here is folder, it will return false as well (and vice versa)
		 */
		abstract public boolean exists();

		/**
		 * Convert to java.io.File
		 * @return java.io.File
		 */
		public java.io.File toJavaFile() {
			return new java.io.File(path);
		}

		public abstract DirectoryElement clone();

		/**
		 * Get the size of the element.
		 * @return Size of the element. 0 if it is a folder.
		 */
		public long getSize() {
			if (isFile()) {
				java.io.File file = new java.io.File(path);
				return file.length();
			}

			else return 0;
		}

		/**
		 * Get file extension
		 * @return File extension. Empty string if it is a folder.
		 */
		public String getFileExtension() {
			if (isFile()) {
				return ((File) this).getFileType();
			}
			return "";
		}
	}

	public static class Folder extends DirectoryElement implements Iterable<DirectoryElement> {
		public List<DirectoryElement> content = new ArrayList<>();

		public Folder(String name, String path, boolean isResource) {
			super(name, path, isResource);
		}

		@Override
		public boolean exists() {
			if (isResource) { // Extra handling for in-jar-folders
				String folderPath = PathUtils.windowsToUnixPath(path);
				folderPath = folderPath.endsWith("/") ? folderPath : folderPath + "/";
				return MyWorldTrafficAddition.class.getResource(folderPath) != null;
			}

			java.io.File file = new java.io.File(path);
			return file.exists() && file.isDirectory();
		}

		/**
		 * Creates a deep copy of the current folder, including its content.
		 */
		@Override
		public Folder clone() {
			var folder = new Folder(this.name, this.path, this.isResource);

			List<DirectoryElement> clonedContent = new ArrayList<>();

			for (DirectoryElement element : this.content)
				clonedContent.add(element.clone());

			folder.content = clonedContent;

			return folder;
		}

		/**
		 * Get a file by its filename from the current folder. Returns null if no matching file is found.
		 * @param name The filename to search for.
		 * @return The File object if found, or null if not found.
		 */
		public @Nullable File getByFilename(String name) {
			for (DirectoryElement element : content) {
				if (element.isFile() && element.name.equals(name)) {
					return (File) element;
				}
			}

			return null; // Return null if no matching file is found
		}

		/**
		 * Add content to the currentFolder
		 * @param directoryElement Element to add
		 */
		public void addContent(DirectoryElement directoryElement) {
			content.add(directoryElement);
		}

		/**
		 * Remove all files from the currentFolder
		 */
		public Folder removeFiles() {
			Iterator<DirectoryElement> iterator = content.iterator();

			while (iterator.hasNext()) {
				DirectoryElement element = iterator.next();
				if (element.isFile()) iterator.remove(); // Remove file safely
				else if (element.isFolder()) ((Folder) element).removeFiles();
			}

			return this;
		}

		/**
		 * Remove all folders from the current directory
		 * @return Folder
		 */
		public Folder removeFoldersCurrentDir() {
			content.removeIf(DirectoryElement::isFolder);
			return this;
		}

		/**
		 * Remove all folders from the entire directory structure and extract all files (from subfolders) to the root folder
		 * @return Folder
		 */
		public Folder concentrateFiles() {
			// Use a list to hold the files to add to rootFolder
			List<DirectoryElement> filesToMove = new ArrayList<>();

			// Helper method to recursively collect files and empty folders
			collectFilesRecursively(this, filesToMove);

			// Add all collected files to the root currentFolder
			this.content.addAll(filesToMove);

			// Optionally, clear the structure by removing all folders now that files are at the root
			this.content.removeIf(DirectoryElement::isFolder);

			return this;
		}

		public List<DirectoryElement> asList() {
			return content;
		}

		/**
		 * Concentrate files by type. File extensions are case-insensitive. File extension must be without a dot
		 * (e.g. "TTF").Attention! Folders will stay and only file that don't match this filetype in the current
		 * Folder will be removed!
		 * @return Folder
		 */
		public Folder concentrateFileType(String fileType) {
			content.removeIf(element -> element.isFile() && !((File) element).getFileType().equalsIgnoreCase(fileType));
			return this;
		}

		/**
		 * Remove all files from the current Folder that don't match the specified filetype. File extensions are
		 * case-insensitive. File extension must be without a dot (e.g. "TTF").
		 * @param fileType Filetype to match
		 * @return Folder
		 */
		public Folder removeFilesByType(String fileType) {
			content.removeIf(element -> element.isFile() && !((File) element).getFileType().equalsIgnoreCase(fileType));
			return this;
		}

		/**
		 * Recursively collect files from subfolders
		 * @param currentFolder The current folder being processed
		 * @param filesToMoveList The list of files to move; Empty list when using method elsewhere
		 */
		private void collectFilesRecursively(Folder currentFolder, List<DirectoryElement> filesToMoveList) {
			Iterator<DirectoryElement> iterator = currentFolder.content.iterator();

			while (iterator.hasNext()) {
				DirectoryElement element = iterator.next();
				if (element.isFile()) {
					// Add files directly to the list
					filesToMoveList.add(element);
					iterator.remove(); // Remove the file from its original location
				} else if (element.isFolder()) {
					// Recursively collect files from subfolders
					collectFilesRecursively((Folder) element, filesToMoveList);
					iterator.remove(); // Remove the empty currentFolder after files are collected
				}
			}
		}

		public int size() {
			return content.size();
		}

		public void deleteObject(DirectoryElement element) {
			content.remove(element);
		}

		public DirectoryElement at(int index) {
			return content.get(index);
		}

		@Override
		public @NotNull Iterator<DirectoryElement> iterator() {
			return content.iterator();
		}
	}

	public static class File extends DirectoryElement {
		/** File extension without the . */
		private String filetype;

		public File(String name, String path, String filetype, boolean isResource) {
			super(name, path, isResource);
			this.filetype = filetype;
		}

		public File(String name, String path, boolean isResource) {
			super(name, path, isResource);
		}

		@Override
		public boolean exists() {
			if (isResource) // Handling for in-jar files
				return MyWorldTrafficAddition.class.getResource(path) != null;

			// Other file types
			java.io.File file = new java.io.File(path);
			return file.exists() && file.isFile();
		}

		/**
		 * Creates a deep copy of the current file.
		 */
		@Override
		public DirectoryElement clone() {
			return new File(this.name, this.path, this.filetype, this.isResource);
		}

		public File(String path, boolean isResource) {
            super(evaluateFileName(path), path, isResource);
        }

		/**
		 * Returns the filetype of a given filename
		 * @param name Name of the file
		 * @return The filetype as String in Uppercase
		 */
		public static String readFileType(String name) {
			return name.substring(name.lastIndexOf(".") + 1).toUpperCase();
		}

		/**
		 * Evaluates the filetype of the file
		 * @return This File with Filetype
		 */
		public File evaluateFileType() {
			this.filetype = readFileType(name);
			return this;
		}

        /**
         * Evaluate the filename from a given path
         * @param path Path to the file
         * @return The filename with the filetype
         */
        public static String evaluateFileName(String path) throws IllegalArgumentException {
            if (path.endsWith("/"))
                throw new IllegalArgumentException("The provided path is a folder, not a file: " + path);

            String[] parts = path.replaceAll("\\\\", "/").split("/");
            return parts[parts.length - 1];
        }

		/**
		 * Get the filetype of this File
		 * @return Filetype as String
		 */
		public String getFileType() {
			return this.filetype;
		}


        public byte[] readBytes() throws IOException, NullPointerException {
			try (BufferedInputStream bis = new BufferedInputStream(
					isResource ? Objects.requireNonNull(MyWorldTrafficAddition.class.getResource(path)).openStream() : new FileInputStream(path)
			)) {
				return bis.readAllBytes();
			}
		}

		public InputStream getInputStream() throws IOException, NullPointerException {
			return isResource ? Objects.requireNonNull(MyWorldTrafficAddition.class.getResource(path)).openStream() : new FileInputStream(path);
		}
	}
}

