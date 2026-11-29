import { Conversation, textOf } from '../../main/ts/conversation';

describe('Conversation', () => {
  it('starts empty (the greeting is not part of it)', () => {
    expect(new Conversation().messages).toHaveLength(0);
  });

  it('adds user messages with sender, ISO timestamp and a TEXT part', () => {
    const conversation = new Conversation();

    const message = conversation.addUserMessage('a\nb', new Date('2026-11-29T14:00:00Z'));

    expect(message).toEqual({
      sender: 'USER',
      timestamp: '2026-11-29T14:00:00.000Z',
      parts: [{ type: 'TEXT', text: 'a\nb' }],
    });
    expect(conversation.messages).toEqual([message]);
  });

  it('keeps messages in order', () => {
    const conversation = new Conversation();
    conversation.addUserMessage('first');
    conversation.add({ sender: 'AIGENY', timestamp: 't', parts: [{ type: 'TEXT', text: 'first' }] });
    conversation.addUserMessage('second');

    expect(conversation.messages.map((m) => m.sender)).toEqual(['USER', 'AIGENY', 'USER']);
  });

  it('extracts the text of a message', () => {
    expect(textOf({ sender: 'USER', timestamp: 't', parts: [{ type: 'TEXT', text: 'hi' }] })).toBe('hi');
  });
});
