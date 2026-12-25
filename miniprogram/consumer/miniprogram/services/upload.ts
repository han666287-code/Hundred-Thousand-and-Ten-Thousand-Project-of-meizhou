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

function readFile(filePath: string): Promise<ArrayBuffer> {
  return new Promise((resolve, reject) => {
    wx.getFileSystemManager().readFile({
      filePath,
      success(result) {
        if (result.data instanceof ArrayBuffer) {
          resolve(result.data)
        } else {
          reject(new Error('文件读取结果不是二进制数据'))
        }
      },
      fail: reject,
    })
  })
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
  const segments = path.split('/')
  return segments[segments.length - 1] || 'upload.bin'
}
