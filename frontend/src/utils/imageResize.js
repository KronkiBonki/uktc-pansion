// Turns a picked image file into a small square JPEG data URL (center-cropped), so profile
// pictures stay tiny (~10-20 KB) no matter how big the original photo was.
export const AVATAR_SIZE = 192;
export const MAX_UPLOAD_BYTES = 10 * 1024 * 1024;

const loadImage = (file) =>
  new Promise((resolve, reject) => {
    const url = URL.createObjectURL(file);
    const image = new Image();
    image.onload = () => {
      URL.revokeObjectURL(url);
      resolve(image);
    };
    image.onerror = () => {
      URL.revokeObjectURL(url);
      reject(new Error("Файлът не може да бъде отворен като снимка."));
    };
    image.src = url;
  });

export const fileToSquareAvatar = async (file, size = AVATAR_SIZE) => {
  if (!file || !file.type.startsWith("image/")) {
    throw new Error("Изберете снимка (JPG или PNG).");
  }
  if (file.size > MAX_UPLOAD_BYTES) {
    throw new Error("Снимката е твърде голяма (до 10 MB).");
  }
  const image = await loadImage(file);
  const side = Math.min(image.naturalWidth, image.naturalHeight);
  const sx = (image.naturalWidth - side) / 2;
  const sy = (image.naturalHeight - side) / 2;

  const canvas = document.createElement("canvas");
  canvas.width = size;
  canvas.height = size;
  const context = canvas.getContext("2d");
  context.fillStyle = "#ffffff";
  context.fillRect(0, 0, size, size);
  context.drawImage(image, sx, sy, side, side, 0, 0, size, size);
  return canvas.toDataURL("image/jpeg", 0.85);
};
