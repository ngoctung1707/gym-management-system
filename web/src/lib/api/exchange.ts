import { ApiError } from "./errors";

/** Gửi một yêu cầu và đọc phản hồi. Mọi thất bại thành `ApiError`, trừ khi bên gọi tự hủy (`AbortError`). */
export async function exchange(send: typeof fetch, url: string, init: RequestInit): Promise<unknown> {
  try {
    const response = await send(url, init);
    if (response.status === 204) {
      return undefined;
    }
    const type = response.headers.get("Content-Type") ?? "";
    if (/[/+]json\b/i.test(type)) {
      const text = await response.text();
      const body = parseJson(text);
      if (!response.ok || body === undefined) {
        throw ApiError.fromBody(response.status, body);
      }
      return body;
    }
    // Endpoint trả JSON mà nhận HTML là phản hồi của máy chủ trung gian; tệp thì không bao giờ là HTML.
    if (!response.ok || /^text\/html\b/i.test(type)) {
      throw ApiError.fromBody(response.status, undefined);
    }
    return await response.blob();
  } catch (error) {
    if (error instanceof ApiError || (error instanceof DOMException && error.name === "AbortError")) {
      throw error;
    }
    throw ApiError.network();
  }
}

function parseJson(text: string): unknown {
  try {
    return JSON.parse(text);
  } catch {
    return undefined;
  }
}
