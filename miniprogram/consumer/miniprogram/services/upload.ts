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
  await putFile(session.uploadUrl, filePath, mimeType)
  return request<UploadedFile>(`/files/${session.uploadNo}/confirm`, { method: 'POST' })
}

function putFile(url: string, filePath: string, mimeType: string): Promise<void> {
  return new Promise((resolve, reject) => {
    wx.uploadFile({
      url,
      filePath,
      name: 'file',
      header: { 'Content-Type': mimeType },
      success(response) {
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
