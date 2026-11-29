import java.util.ArrayList;
import java.util.Collections;

/**
 * Mutable text buffer backed by a gap-buffer structure for fast local insertions,
 * deletions, and cursor movement around the active editing position.
 */
public class GapBuffer {

    private ArrayList<Character> buffer;
    private int gapstart;
    private int gapend;
    private line lineTracker;

    /**
     * Constructs an empty {@code GapBuffer} with an initial gap capacity of 10 characters.
     */
    public GapBuffer(){
        buffer = new ArrayList<>();
        gapstart=0;
        gapend=10;
        for(int i =gapstart ;i < gapend ;i++){
            buffer.add('\0');
        }
    }

    /**
     * Constructs a {@code GapBuffer} initialized with the specified text and places
     * the cursor at the end.
     *
     * @param text initial text to insert (ignored if {@code null})
     */
    public GapBuffer(String text){
        this();
        insert(text);
    }

    /**
     * Attaches a {@link line} tracker to receive incremental insert and delete notifications.
     *
     * @param lineTracker the line tracker to attach, or {@code null} to detach
     */
    public void setLineTracker(line lineTracker){
        this.lineTracker = lineTracker;
    }

    /**
     * Inserts a single character at the current cursor position and advances the cursor.
     *
     * @param c the character to insert
     */
    public void insert(char c){
        if(gapstart == gapend){
            expandGap();
        }
        int pos = gapstart;
        buffer.set(gapstart,c);
        gapstart++;
        if(lineTracker != null){
            lineTracker.onInsert(pos, c);
        }
    }

    /**
     * Inserts all characters of the given string at the current cursor position.
     *
     * @param text the string to insert (no-op if {@code null})
     */
    public void insert(String text){
        if(text == null){
            return;
        }
        for(int i = 0; i < text.length(); i++){
            insert(text.charAt(i));
        }
    }

    /**
     * Doubles the gap capacity (with a minimum growth of 10 slots) when the gap is full.
     */
    private void expandGap(){

        int newgapsize = Math.max(10,buffer.size());
        buffer.addAll(gapend, Collections.nCopies(newgapsize, '\0'));
        gapend =  gapend + newgapsize;
    }

    /**
     * Deletes the character immediately before the cursor (backspace). Does nothing if
     * the cursor is at the start of the buffer.
     */
    public void delete(){
        if(gapstart > 0){
            gapstart--;
            char deleted = buffer.get(gapstart);
            buffer.set(gapstart,'\0');
            if(lineTracker != null){
                lineTracker.onDelete(gapstart, deleted);
            }
        }
    }

    /**
     * Deletes the character immediately after the cursor (forward delete). Does nothing
     * if the cursor is at the end of the buffer.
     */
    public void deleteForward(){
        if(gapend < buffer.size()){
            char deleted = buffer.get(gapend);
            buffer.set(gapend, '\0');
            gapend++;
            if(lineTracker != null){
                lineTracker.onDelete(gapstart, deleted);
            }
        }
    }

    /**
     * Deletes all characters in the half-open range {@code [start, end)} and leaves
     * the cursor at {@code start}.
     *
     * @param start inclusive start index
     * @param end   exclusive end index
     * @throws IndexOutOfBoundsException if the range is invalid
     */
    public void deleteRange(int start, int end){
        checkRange(start, end);
        moveCursor(end);
        for(int i = 0; i < end - start; i++){
            delete();
        }
    }

    /**
     * Moves the cursor one character to the left, if not already at index {@code 0}.
     */
    public void left(){
        if(gapstart > 0){
            gapstart--;
            gapend--;
            buffer.set(gapend,buffer.get(gapstart));
            buffer.set(gapstart,'\0');
        }
    }

    /**
     * Moves the cursor one character to the right, if not already at the end of the buffer.
     */
    public void right(){
        if(gapend<buffer.size()){
            buffer.set(gapstart,buffer.get(gapend));
            buffer.set(gapend,'\0');
            gapstart++;
            gapend++;
        }
    }

    /**
     * Moves the cursor to the specified logical character index.
     *
     * @param pos target cursor position in {@code [0, length()]}
     * @throws IndexOutOfBoundsException if {@code pos} is out of bounds
     */
    public void moveCursor(int pos){
        if(pos < 0 || pos > length()){
            throw new IndexOutOfBoundsException("Cursor position out of bounds: " + pos);
        }
        while(gapstart > pos){
            left();
        }
        while(gapstart < pos){
            right();
        }
    }

    /**
     * Returns the total number of characters currently stored in the buffer, excluding the gap.
     *
     * @return the logical text length
     */
    public int length(){
        return buffer.size() - (gapend - gapstart);
    }

    /**
     * Returns the current zero-based cursor position in the buffer.
     *
     * @return the cursor offset
     */
    public int getCursorPosition(){
        return gapstart;
    }

    /**
     * Returns the character at the specified logical index.
     *
     * @param index zero-based character index in {@code [0, length() - 1]}
     * @return the character at {@code index}
     * @throws IndexOutOfBoundsException if {@code index} is out of bounds
     */
    public char charAt(int index){
        if(index < 0 || index >= length()){
            throw new IndexOutOfBoundsException("Index out of bounds: " + index);
        }
        if(index < gapstart){
            return buffer.get(index);
        }
        return buffer.get(index + (gapend - gapstart));
    }

    /**
     * Returns the substring spanning the half-open range {@code [start, end)}.
     *
     * @param start inclusive start index
     * @param end   exclusive end index
     * @return the substring in {@code [start, end)}
     * @throws IndexOutOfBoundsException if the range is invalid
     */
    public String substring(int start, int end){
        checkRange(start, end);
        StringBuilder sb = new StringBuilder(end - start);
        for(int i = start; i < end; i++){
            sb.append(charAt(i));
        }
        return sb.toString();
    }

    /**
     * Returns the full text content of the buffer as a {@link String}.
     *
     * @return the entire buffer text
     */
    public String getText(){
        StringBuilder sb = new StringBuilder(length());
        for(int i = 0; i < gapstart; i++){
            sb.append(buffer.get(i));
        }
        for(int i = gapend; i < buffer.size(); i++){
            sb.append(buffer.get(i));
        }
        return sb.toString();
    }

    /**
     * Returns the full text content of the buffer.
     *
     * @return the entire buffer text
     */
    @Override
    public String toString(){
        return getText();
    }

    /**
     * Validates that {@code [start, end)} lies within {@code [0, length()]}.
     *
     * @param start inclusive start index
     * @param end   exclusive end index
     * @throws IndexOutOfBoundsException if the range is invalid
     */
    private void checkRange(int start, int end){
        if(start < 0 || end > length() || start > end){
            throw new IndexOutOfBoundsException("Invalid range: [" + start + ", " + end + ")");
        }
    }



    
}
