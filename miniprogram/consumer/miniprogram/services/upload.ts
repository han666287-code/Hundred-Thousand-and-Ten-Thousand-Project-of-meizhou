import { request } from './request'

interface UploadSession {
  uploadNo: string
  uploadUrl: string
  expiresAt: string
}

interface UploadedFile {
  fileNo: string
  scanStatus: string
  status: string
}

export async function upload(
  filePath: string,
  mimeType: string,
  sizeBytes: number,
  businessType: string,
  businessId?: string,
): Promise<UploadedFile> {
  const session = await request<UploadSession>('/files/upload-sessions', {
    method: 'POST',
    data: {
      originalName: fileName(filePath),
      mimeType,
      sizeBytes,
      businessType,
      businessId,
    },
  })
  const content = await readFile(filePath)
  await putFile(session.uploadUrl, content, mimeType)
  return request<UploadedFile>(`/files/${session.uploadNo}/confirm`, { method: 'POST' })
}

export function mimeTypeForFile(
  filePath: string,
  fileType: 'image' | 'video',
): string {
  const clean = filePath.split('?')[0].toLowerCase()
  if (clean.endsWith('.png')) {
    return 'image/png'
  }
  if (clean.endsWith('.webp')) {
    return 'image/webp'
  }
  if (clean.endsWith('.jpg') || clean.endsWith('.jpeg')) {
    return 'image/jpeg'
  }
  if (clean.endsWith('.mp4')) {
    return 'video/mp4'
  }
  return fileType === 'video' ? 'video/mp4' : 'image/jpeg'
}

function readFile(filePath: string): Promise<ArrayBuffer> {
  return new Promise((resolve, reject) => {
    wx.getFileSystemManager().readFile({
      filePath,
      success(result) {
        const bytes = toArrayBuffer(result.data)
        if (bytes) {
          resolve(bytes)
          return
        }
        readAsBase64(filePath).then(resolve).catch(() => {
          reject(new Error(
            `文件读取结果不是二进制数据（${Object.prototype.toString.call(result.data)}）`,
          ))
        })
      },
      fail: reject,
    })
  })
}

function readAsBase64(filePath: string): Promise<ArrayBuffer> {
  return new Promise((resolve, reject) => {
    wx.getFileSystemManager().readFile({
      filePath,
      encoding: 'base64',
      success(result) {
        if (typeof result.data === 'string') {
          resolve(wx.base64ToArrayBuffer(result.data))
          return
        }
        const bytes = toArrayBuffer(result.data)
        if (bytes) {
          resolve(bytes)
          return
        }
        reject(new Error('base64 文件读取结果不合法'))
      },
      fail: reject,
    })
  })
}

function toArrayBuffer(data: unknown): ArrayBuffer | null {
  if (isArrayBuffer(data)) {
    return copyBytes(new Uint8Array(data as ArrayBuffer))
  }
  if (ArrayBuffer.isView(data)) {
    return copyBytes(new Uint8Array(
      data.buffer,
      data.byteOffset,
      data.byteLength,
    ))
  }
  return null
}

function isArrayBuffer(value: unknown): boolean {
  return value instanceof ArrayBuffer
    || Object.prototype.toString.call(value) === '[object ArrayBuffer]'
}

function copyBytes(view: Uint8Array): ArrayBuffer {
  const copy = new Uint8Array(view.byteLength)
  copy.set(view)
  return copy.buffer
}

function putFile(url: string, content: ArrayBuffer, mimeType: string): Promise<void> {
  return new Promise((resolve, reject) => {
    wx.request({
      url,
      method: 'PUT',
      data: content,
      header: { 'Content-Type': mimeType },
      success(response: { statusCode: number; data: unknown }) {
        if (response.statusCode >= 200 && response.statusCode < 300) {
          resolve()
        } else {
          reject({ statusCode: response.statusCode, body: response.data })
        }
      },
      fail: reject,
    })
  })
}

function fileName(path: string): string {
  const segments = path.split('?')[0].split('/')
  return segments[segments.length - 1] || 'upload.bin'
}
