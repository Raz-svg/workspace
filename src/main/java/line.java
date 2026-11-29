import java.util.ArrayList;

/**
 * Tracks logical line boundaries for a {@link GapBuffer} using an ordered list
 * of line-start character offsets. Supports {@code O(log L)} offset-to-line
 * lookups via binary search and incremental updates on character insertion and deletion.
 */
public class line {

    private ArrayList<Integer> lineStarts;
    private GapBuffer buffer;

    /**
     * Creates a line tracker bound to the given {@link GapBuffer}, registers itself
     * to receive edit notifications, and indexes any existing buffer contents.
     *
     * @param buffer the text buffer to track
     */
    public line(GapBuffer buffer){
        this.buffer = buffer;
        this.lineStarts = new ArrayList<>();
        this.buffer.setLineTracker(this);
        rebuild();
    }

    /**
     * Rebuilds the entire line-start table by scanning {@code buffer} for newline
     * characters. Line 0 always starts at offset {@code 0}.
     */
    public void rebuild(){
        lineStarts.clear();
        lineStarts.add(0);
        for(int i = 0; i < buffer.length(); i++){
            if(buffer.charAt(i) == '\n'){
                lineStarts.add(i + 1);
            }
        }
    }

    /**
     * Incrementally updates the line-start table after inserting a character.
     * Shifts all subsequent line starts by {@code +1}, and adds a new line entry
     * if the inserted character is {@code '\n'}.
     *
     * @param pos the zero-based buffer offset where the character was inserted
     * @param c   the inserted character
     */
    public void onInsert(int pos, char c){
        int lineIndex = getLineAtOffset(pos);
        shiftLinesFrom(lineIndex + 1, 1);
        if(c == '\n'){
            lineStarts.add(lineIndex + 1, pos + 1);
        }
    }

    /**
     * Incrementally updates the line-start table after deleting a character.
     * Merges the following line if {@code deletedChar} was {@code '\n'} and shifts
     * all subsequent line starts by {@code -1}.
     *
     * @param pos         the zero-based buffer offset of the character before deletion
     * @param deletedChar the character that was removed
     */
    public void onDelete(int pos, char deletedChar){
        int lineIndex = getLineAtOffset(pos);
        if(deletedChar == '\n' && lineIndex + 1 < lineStarts.size()){
            lineStarts.remove(lineIndex + 1);
        }
        shiftLinesFrom(lineIndex + 1, -1);
    }

    /**
     * Finds the zero-based line index containing the given buffer offset using binary search.
     *
     * @param offset a valid buffer offset in {@code [0, buffer.length()]}
     * @return the zero-based line index containing {@code offset}
     * @throws IndexOutOfBoundsException if {@code offset < 0} or {@code offset > buffer.length()}
     */
    public int getLineAtOffset(int offset){
        if(offset < 0 || offset > buffer.length()){
            throw new IndexOutOfBoundsException("Offset out of bounds: " + offset);
        }

        int low = 0;
        int high = lineStarts.size() - 1;
        while(low <= high){
            int mid = low + (high - low) / 2;
            int start = lineStarts.get(mid);
            if(start == offset){
                return mid;
            }
            if(start < offset){
                low = mid + 1;
            }
            else{
                high = mid - 1;
            }
        }
        return high;
    }

    /**
     * Returns the total number of logical lines in the buffer (at least {@code 1}).
     *
     * @return the number of lines
     */
    public int getLineCount(){
        return lineStarts.size();
    }

    /**
     * Returns the zero-based starting buffer offset of the given line.
     *
     * @param lineIndex zero-based line index
     * @return the starting offset of the line
     * @throws IndexOutOfBoundsException if {@code lineIndex} is out of range
     */
    public int getLineStart(int lineIndex){
        checkLineIndex(lineIndex);
        return lineStarts.get(lineIndex);
    }

    /**
     * Returns the exclusive ending offset of the given line (the index of its trailing
     * {@code '\n'}, or {@code buffer.length()} for the last line).
     *
     * @param lineIndex zero-based line index
     * @return the exclusive end offset of the line's text content
     * @throws IndexOutOfBoundsException if {@code lineIndex} is out of range
     */
    public int getLineEnd(int lineIndex){
        checkLineIndex(lineIndex);
        if(lineIndex < lineStarts.size() - 1){
            return lineStarts.get(lineIndex + 1) - 1;
        }
        return buffer.length();
    }

    /**
     * Returns the number of characters on the given line, excluding its trailing {@code '\n'}.
     *
     * @param lineIndex zero-based line index
     * @return the line length in characters
     * @throws IndexOutOfBoundsException if {@code lineIndex} is out of range
     */
    public int getLineLength(int lineIndex){
        return getLineEnd(lineIndex) - getLineStart(lineIndex);
    }

    /**
     * Returns the zero-based column offset of {@code offset} within its line.
     *
     * @param offset a valid buffer offset in {@code [0, buffer.length()]}
     * @return the zero-based column index on the line
     * @throws IndexOutOfBoundsException if {@code offset} is out of range
     */
    public int getColumn(int offset){
        int lineIndex = getLineAtOffset(offset);
        return offset - getLineStart(lineIndex);
    }

    /**
     * Converts a {@code (lineIndex, column)} pair into a buffer offset, clamping
     * {@code column} to the valid range of that line.
     *
     * @param lineIndex zero-based line index
     * @param column    desired zero-based column on the line
     * @return the clamped buffer offset within {@code [getLineStart(lineIndex), getLineEnd(lineIndex)]}
     * @throws IndexOutOfBoundsException if {@code lineIndex} is out of range
     */
    public int getOffset(int lineIndex, int column){
        int start = getLineStart(lineIndex);
        int end = getLineEnd(lineIndex);
        return Math.min(start + Math.max(0, column), end);
    }

    /**
     * Returns the text of the given line, excluding any trailing {@code '\n'}.
     *
     * @param lineIndex zero-based line index
     * @return the line's text content
     * @throws IndexOutOfBoundsException if {@code lineIndex} is out of range
     */
    public String getLineText(int lineIndex){
        return buffer.substring(getLineStart(lineIndex), getLineEnd(lineIndex));
    }

    /**
     * Shifts all stored line-start offsets from {@code startLineIndex} through the end
     * of the table by {@code delta}.
     *
     * @param startLineIndex first line index to shift
     * @param delta          signed offset adjustment ({@code +1} or {@code -1})
     */
    private void shiftLinesFrom(int startLineIndex, int delta){
        for(int i = startLineIndex; i < lineStarts.size(); i++){
            lineStarts.set(i, lineStarts.get(i) + delta);
        }
    }

    /**
     * Validates that {@code lineIndex} falls within {@code [0, lineStarts.size() - 1]}.
     *
     * @param lineIndex zero-based line index to validate
     * @throws IndexOutOfBoundsException if {@code lineIndex} is out of bounds
     */
    private void checkLineIndex(int lineIndex){
        if(lineIndex < 0 || lineIndex >= lineStarts.size()){
            throw new IndexOutOfBoundsException("Line index out of bounds: " + lineIndex);
        }
    }
}
