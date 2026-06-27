package cz.trinera.anakon.data_importer.common.marc;

import lombok.extern.slf4j.Slf4j;
import org.xbib.marc.MarcField;
import org.xbib.marc.xml.MarcContentHandler;
import org.xml.sax.SAXException;

import java.lang.reflect.Field;

@Slf4j
public class MarcExtendedContentHandler extends MarcContentHandler {

    @Override
    public void endElement(String uri, String localName, String qName) throws SAXException {
        switch (localName) {
            case CONTROLFIELD: {
                MarcField.Builder marcField = stack.peek();
                assert marcField != null;

                if (!marcField.isControl()) {
                    log.warn("Unknown control field: {}", marcField.tag());
                }

                setIsControl(marcField, true);
                break;
            }
            case DATAFIELD: {
                MarcField.Builder marcField = stack.peek();
                assert marcField != null;

                setIsControl(marcField, false);
                break;
            }
        }
        super.endElement(uri, localName, qName);
    }

    private void setIsControl(MarcField.Builder marcField, Boolean value) {
        try {
            Field isControl = marcField.getClass().getDeclaredField("isControl");
            isControl.setAccessible(true);

            isControl.set(marcField, value);

            isControl.setAccessible(false);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }
}
